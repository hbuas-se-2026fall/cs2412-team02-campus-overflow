# 实验六 · 跨模块事件幂等与发件箱阻塞修复（成员C）

对应分工：PB-18 / PB-39 —— “移除 Reputation、Discovery 行走骨架空实现；排查修复 1–2 个跨模块协作 BUG（发件箱阻塞、事件重放）；补齐幂等性测试”。

## 1. Reputation 行走骨架清零

`co-reputation` 内所有 `TODO(S3)` / `UnsupportedOperationException` 已替换为真实实现：

- 领域层：`ReputationRulebook`（投票增量、每日上限、初始积分）、`ReputationAccount`（冻结/扣减/退款）、`Bounty`（状态机）、`BadgePolicy`、`AcademicTerm`；
- 应用层：`ReputationEventHandlers`（注册开户、采纳 +15、投票增量与日上限、首答/教师认证徽章）、`ReputationLedgerService`（已有实现，补充幂等测试）、`BadgeService`、`BountyService`（发起冻结、采纳结算、到期退款）、`ReputationQueryService`、`ReputationApiImpl`、`LeaderboardService`、`ReconciliationService`。

验证：

```text
mvn -pl co-reputation/co-reputation-domain -am test       -> 15/15 通过
mvn -pl co-reputation/co-reputation-application -am test  -> 13/13 通过
```

> 2026-12-01 已合入最新 develop（A 的搜索投影、D 的前端页面、汤婉莹的 reputation/UI）；本分支补齐通知领域 `MentionParser` / `Notification` 后，`co-discovery-domain` 的行走骨架测试也已通过。当前全量 `mvn test` 为 BUILD SUCCESS。

## 2. BUG 1：发件箱队头阻塞（head-of-line blocking）

### 现象

清库联调时 `outbox_event` 中问答事件长期 `published_at IS NULL`、`attempts` 递增，后续事件全部排队：

```text
id  event_type                         published_at  attempts
4   qa.api.event.QuestionPostedEvent   NULL          3
5   qa.api.event.AnswerSubmittedEvent  NULL          3
6   qa.api.event.AnswerAcceptedEvent   NULL          3
7   reputation.api.event.BadgeAwardedEvent NULL       3
8   reputation.api.event.ReputationChangedEvent 2026-11-30... 0
9   reputation.api.event.BadgeAwardedEvent NULL       2
```

### 根因

`OutboxRelay` 为保序采用“遇到失败即停止本批”的策略，并对所有异常按指数退避重试。订阅方仍是 walking-skeleton 时抛出的 `UnsupportedOperationException` 是**永久失败**，重试 10 次也不会成功；在这段时间里，同一批中与它无关的事件（采纳、声誉、徽章）全部被阻塞，最坏阻塞约 20 分钟。

### 修复

新增 `OutboxFailureClassifier`，把“重试也不会成功”的异常（`UnsupportedOperationException`、`IllegalArgumentException`、`ClassNotFoundException`、`JsonProcessingException`、`LinkageError`）判定为永久失败；`OutboxRelay` 对永久失败：

1. 立即把 `attempts` 置为 `max-attempts`、`locked_until=NULL`，`last_error` 前缀 `DEAD_LETTER:`；
2. 计入 `co_outbox_dead_lettered_total` 指标并继续处理本批后续事件；
3. 瞬时失败（SQL 死锁、连接中断等）保持原有指数退避与保序语义。

这样坏事件不再拖住整条发件箱；运维可在修复订阅方后把 `attempts` 清零重放（脚本内 `outbox_event` 保留 7 天）。

### 验证

把 4/5/6/7/9 号事件 `attempts` 重置为 0 后重启应用，5 个事件在 1 秒内全部进入死信，后续事件继续投递：

```text
事件永久失败，已进入死信并继续投递后续事件 id=4 ... SearchIndexProjector.on 尚未实现
事件永久失败，已进入死信并继续投递后续事件 id=5 ... NotificationProjector.on 尚未实现
事件永久失败，已进入死信并继续投递后续事件 id=6 ... NotificationProjector.on 尚未实现
事件永久失败，已进入死信并继续投递后续事件 id=7 ... NotificationProjector.on 尚未实现
事件永久失败，已进入死信并继续投递后续事件 id=9 ... NotificationProjector.on 尚未实现
```

单测：`OutboxFailureClassifierTest`（永久/瞬时/包装异常 5 个用例）。

## 3. BUG 2：事件重放导致重复记账

至少一次投递意味着同一事件可能被再次分发（中继超时、人工重放、进程重启）。Reputation 的幂等由三层约束共同保证：

| 副作用 | 幂等键 / 守卫 |
|---|---|
| 声誉流水与余额 | `rep_ledger.uk_ledger_event(event_id,user_id,reason)`，`ReputationLedgerService.record` 先 `exists` 再写 |
| 徽章 | `rep_badge.uk_badge(user_id,badge_code)`，`BadgeService.grant` 先 `has` 再授予 |
| 悬赏结算 | `Bounty` 状态机，仅 `OPEN` 可 `award/close`，重放时 `findOpenByQuestion` 为空直接返回 |
| 排行榜 | `processed_event(event_id,consumer)`，`LeaderboardService` 在加分前 `markProcessed` |

### 重放演练

1. 完成“提问 → 回答 → 采纳”，回答者声誉 +15，徽章 2 枚；
2. 手工把 `AnswerAcceptedEvent` 的 `published_at` 置空、`attempts=0`，重启中继强制重放；
3. 核对数据库：

```text
ledger_rows  ledger_sum
1            15

user_id  reputation
3        15

badge_rows
2
```

重放后流水仍为 1 条、声誉仍为 15、徽章仍为 2 枚，未产生重复记账。对应单测：`ReputationLedgerServiceTest.replayedEventIsIgnoredByLedgerUniqueKey`、`BountyServiceTest.acceptingSomeoneElseAnswerAwardsBountyOnce`（含二次 `settleOnAccept` 断言）。

## 4. 应用层测试补充（13 个）

| 测试类 | 覆盖点 |
|---|---|
| `ReputationLedgerServiceTest` | 重复事件不记账、首次记账发布事件、0 增量不落账 |
| `ReputationEventHandlersTest` | 投票每日上限（195+10 → 5）、自投忽略、自采纳仍结算悬赏、教师注册送 1000 积分 |
| `BountyServiceTest` | 发起冻结积分、自采纳退款、他人采纳只结算一次 |
| `ReputationQueryServiceTest` | 他人不可见积分、本人可见、流水仅本人/管理员可查 |

## 5. 结论

- 发件箱遇到永久失败不再阻塞无关事件，且有死信指标可观测；
- Reputation 的事件重放在流水、徽章、悬赏、排行榜四个副作用上均幂等；
- 以上行为均有单测与一次真实的“清库 + 重放”演练佐证。