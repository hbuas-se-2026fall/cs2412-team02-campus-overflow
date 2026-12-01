# 实验六 · 数据库迁移脚本评审与集成验证（成员C）

> 结论：仓库内 5 份版本化 Flyway 脚本完整覆盖 20 张业务表；`ddl-auto=none`，不存在 JPA 自动建表或本机手工建表依赖。已在**清空后的 MySQL 8.0** 上从零执行迁移并成功启动后端，二次启动 Flyway 判定 `up to date`。交付物是 Git 仓库内的 SQL 脚本与本评审记录，不是个人本机数据库实例。

## 1. 迁移脚本清单

| 顺序 | 版本 | 上下文 | 脚本 | 创建的表 |
|---|---|---|---|---|
| 1 | 202609010001 | platform | `co-bootstrap/src/main/resources/db/migration/platform/V202609010001__platform_init.sql` | `outbox_event`、`processed_event`、`audit_log` |
| 2 | 202609010100 | identity | `co-identity/co-identity-infrastructure/src/main/resources/db/migration/identity/V202609010100__identity_init.sql` | `id_user`、`id_course`、`id_course_member` |
| 3 | 202609010200 | qa | `co-qa/co-qa-infrastructure/src/main/resources/db/migration/qa/V202609010200__qa_init.sql` | `qa_question`、`qa_question_tag`、`qa_tag`、`qa_answer`、`qa_comment`、`qa_vote` |
| 4 | 202609010300 | reputation | `co-reputation/co-reputation-infrastructure/src/main/resources/db/migration/reputation/V202609010300__reputation_init.sql` | `rep_account`、`rep_ledger`、`rep_bounty`、`rep_badge` |
| 5 | 202609010400 | discovery | `co-discovery/co-discovery-infrastructure/src/main/resources/db/migration/discovery/V202609010400__discovery_init.sql` | `dis_search_doc`、`dis_question_tag`、`dis_notification` |

`application.yml` 中：

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: none
  flyway:
    enabled: true
    locations: classpath:db/migration/platform,classpath:db/migration/identity,classpath:db/migration/qa,classpath:db/migration/reputation,classpath:db/migration/discovery
```

五个目录互不干扰，版本号全局有序；换库/换机器只需启动应用，Flyway 自动建表。

## 2. 表—实体映射核对

| 表 | 对应 JPA 实体 / 适配器 | 核对结果 |
|---|---|---|
| `qa_question` | `QuestionJpaEntity` | 字段、索引、`@Version` 一致 |
| `qa_question_tag` | `QuestionJpaEntity.@ElementCollection` | 联合主键一致 |
| `qa_tag` | `JdbcTagRepository` | 计数列一致 |
| `qa_answer` | `AnswerJpaEntity` | 含 `endorsed_by`、软删除 |
| `qa_comment` | `CommentJpaEntity` | 含 `parent_id`、`target_type` |
| `qa_vote` | `VoteJpaEntity` | `uk_vote(voter_id,target_type,target_id)` 兜底重复投票 |
| `rep_account` | `AccountJpaEntity` | 含 `@Version`、可用/冻结积分 |
| `rep_ledger` | `LedgerJpaEntity` | `uk_ledger_event(event_id,user_id,reason)` 是事件幂等键 |
| `rep_bounty` | `BountyJpaEntity` | 状态机字段齐全 |
| `rep_badge` | `BadgeJpaEntity` | `uk_badge(user_id,badge_code)` 防重复授予 |
| `dis_search_doc` | `JdbcSearchIndex` | ngram 全文索引 |
| `dis_question_tag` | 搜索投影标签表 | 联合主键一致 |
| `dis_notification` | `NotificationJpaEntity` | `uk_notification_event(source_event_id,recipient_id)` |
| `id_user` / `id_course` / `id_course_member` | Identity 实体 | 唯一键与加密列一致 |
| `outbox_event` / `processed_event` / `audit_log` | 平台 JDBC 适配器 | 发件箱、消费幂等、审计 |

未发现“实体有字段、脚本无列”或“脚本有表、代码无实体”的漂移。

## 3. 清库建表演练（可复现）

前置：MySQL 8（本机用 8.0.46；Testcontainers/CI 使用同版本系 8.0.x），库 `campus_overflow` 为空。

```sql
-- 删除全部业务表与 flyway_schema_history 后，库为空
SHOW TABLES;  -- Empty set
```

启动后端（dev profile）：

```powershell
java -Djava.io.tmpdir=<writable-tmp> -jar co-bootstrap/target/campus-overflow.jar
```

启动日志关键片段：

```text
Database: jdbc:mysql://127.0.0.1:3306/campus_overflow...
Schema history table `campus_overflow`.`flyway_schema_history` does not exist yet
Successfully validated 5 migrations (execution time 00:00.072s)
Current version of schema `campus_overflow`: << Empty Schema >>
Migrating schema `campus_overflow` to version "202609010001 - platform init"
Migrating schema `campus_overflow` to version "202609010100 - identity init"
Migrating schema `campus_overflow` to version "202609010200 - qa init"
Migrating schema `campus_overflow` to version "202609010300 - reputation init"
Migrating schema `campus_overflow` to version "202609010400 - discovery init"
Successfully applied 5 migrations to schema `campus_overflow`, now at version v202609010400
Tomcat started on port 8080
Started CampusOverflowApplication in 18.162 seconds
```

迁移后核对：

```text
mysql> SHOW TABLES;
audit_log, dis_notification, dis_question_tag, dis_search_doc, flyway_schema_history,
id_course, id_course_member, id_user, outbox_event, processed_event,
qa_answer, qa_comment, qa_question, qa_question_tag, qa_tag, qa_vote,
rep_account, rep_badge, rep_bounty, rep_ledger          -- 20 张（含 flyway_schema_history）

mysql> SELECT installed_rank, version, description, success FROM flyway_schema_history;
1  202609010001  platform init    1
2  202609010100  identity init    1
3  202609010200  qa init          1
4  202609010300  reputation init  1
5  202609010400  discovery init   1
```

二次启动（同一库）：

```text
Schema `campus_overflow` is up to date. No migration necessary.
```

说明迁移可重复执行、不会重复建表。完整 DDL 见 [`schema-export.sql`](./schema-export.sql)（`mysqldump --no-data` 导出）。

## 4. 防回归门禁

新增 `SchemaMigrationContractTest`（不依赖 Docker，CI 可直接跑）：

- 断言 `classpath*:db/migration/*/*.sql` 恰好 5 份，命名符合 `V<version>__<description>.sql`；
- 用正则汇总所有 `CREATE TABLE`，与 20 张表的清单**完全一致**（多表/漏表都会失败）；
- 断言 `application.yml` 含 `ddl-auto: none` 与五个 Flyway locations。

Testcontainers 侧由既有 `CampusOverflowFlowIT` 使用 `mysql:8.0.39` 启动真实 MySQL 并让 Flyway 自动建表；其容器参数（utf8mb4、ngram、UTC）与 `deploy/docker-compose.yml` 一致。

## 5. 评审结论与交付

- [x] 所有表由 Git 内 Flyway 脚本管理，无 JPA 自动建表、无本机手工建表前置。
- [x] 脚本可在空库一次性成功执行，二次启动幂等。
- [x] 表结构与应用实体/查询列一致。
- [x] 新增静态契约测试，防止后续新增表绕过 Flyway。
- [x] 交付 `schema-export.sql` 作为迁移结果的 DDL 证据。

遗留说明：`dis_search_doc` 的 ngram 全文索引依赖 MySQL 8 与 `ngram_token_size=2`；本地/CI 需使用 MySQL 8 镜像（仓库 compose 与 Testcontainers 已配置），不要用 MySQL 5.7 验证。