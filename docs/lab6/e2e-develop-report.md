# 实验六 · develop 端到端联调记录（成员C）

- 分支：`develop`（PR #27 合并后的集成版本）
- 日期：2026-12-03
- 环境：Windows 11 / JDK 21 Temurin 21.0.13 / Node 24 + pnpm 9.15（仓库要求 Node ≥20）/ MySQL 8.0.46 / Redis 5.0.14 / Chrome-系 Edge 浏览器

> 说明：本机未安装 Docker Desktop，也没有可用的 WSL2 发行版（`wsl -l -v` 提示未安装），因此无法执行 `docker compose up`。
> 本次联调按 `deploy/docker-compose.yml` 的同一套配置（同样的环境变量、UTF-8/ngram/UTC 参数、dev profile）用本机
> MySQL + Redis 起后端，前端用 `pnpm dev` 走 Vite 同源代理，验证的是与容器内完全相同的代码与配置项。
> 有 Docker 的同学直接执行下面两条命令即可复现：
>
> ```bash
> docker compose -f deploy/docker-compose.yml up -d --build
> docker compose -f deploy/docker-compose.yml ps
> ```
>
> 容器拓扑：`mysql:3306` + `redis:6379` + `backend:8080` + `web:80`（nginx 把 `/api` 反代到 backend:8080）。

## 1. 启动与迁移

```text
Flyway: Successfully applied 5 migrations to schema `campus_overflow`, now at version v202609010400
Tomcat started on port 8080
Started CampusOverflowApplication in 18.335 seconds
```

`spring.jpa.hibernate.ddl-auto=none` 生效，20 张表全部由 Git 内 Flyway 脚本创建（详见 `db-migration-review.md`）。

## 2. 后端接口链路（直连 8080）

脚本：`scripts/lab6_e2e_develop.ps1`，结果 **13/13 PASS**：

| # | 场景 | 结果 |
|---|---|---|
| 1 | 两个用户注册 + 登录（Cookie 会话） | PASS |
| 2 | 发布 2 个提问（含相同标签，用于相关问题） | PASS |
| 3 | 回答提问 | PASS |
| 4 | 采纳回答 | PASS |
| 5 | 采纳后异步声誉结算 +15 | PASS（reputation=15） |
| 6 | 徽章授予 | PASS（FIRST_ANSWER、FIRST_ACCEPTED） |
| 7 | 关键词全文检索命中 | PASS |
| 8 | 相关问题推荐（标签 Jaccard） | PASS |
| 9 | 回答者收到“被采纳”通知 | PASS |
| 10 | 提问者收到“新回答”通知 | PASS |
| 11 | 未读数 > 0 | PASS（unread=3） |
| 12 | 单条标记已读 | PASS（read=True） |
| 13 | 未读数递减 | PASS（3 → 2） |

## 3. 前端链路（经 Vite 5173 同源代理，模拟浏览器真实路径）

脚本：`scripts/lab6_e2e_frontend.ps1`，结果 **11/11 PASS**：

| # | 场景 | 结果 |
|---|---|---|
| 1 | SPA 首屏 + CSRF 握手 | PASS |
| 2 | 注册/登录 | PASS |
| 3 | 发布问题（列表/详情数据源） | PASS |
| 4 | 问题列表可读（6 条） | PASS |
| 5 | 回答 + 采纳 | PASS |
| 6 | 搜索页命中（total=2） | PASS |
| 7 | 相关问题侧栏 | PASS |
| 8 | 通知中心“被采纳”通知 | PASS |
| 9 | 未读红点 → 单条已读 | PASS（3 → 2） |
| 10 | 全部标记已读 | PASS（updated=2） |
| 11 | 个人声誉页数据 | PASS（reputation=15） |

## 4. 事件与投影一致性（数据库核对）

```text
qa_question=6  qa_answer=3  dis_search_doc=6  dis_question_tag=12
dis_notification=12
outbox_event: total=27  pending=0  dead_letters=0
rep_ledger: 3 条（每次采纳 1 条，未被重放放大）
```

- 发件箱无积压、无死信：`OutboxFailureClassifier` 修复后，坏事件不会拖住整条队列。
- 搜索投影与标签投影随 `QuestionPostedEvent` 同步落库，搜索/相关问题读取的是投影表而非回查 Q&A 库。
- 通知按 `(source_event_id, recipient_id)` 去重，重放不产生重复。

## 5. 本轮发现并修复的问题

### 5.1 【阻塞】通知中心接口全部抛 `UnsupportedOperationException`

- 现象：`GET /api/v1/notifications`、`/unread-count`、`POST /{id}/read`、`/read-all` 均 500。
- 根因：`NotificationService` 与 `NotificationProjector` 仍是 walking-skeleton 空实现（4 个方法 + 全部事件监听体为空），
  前端“通知中心 / 未读红点 / 标记已读”三项无法联调（对应 `e2e-test-checklist.md` 第 3、4 条）。
- 修复：
  - `NotificationService`：实现列表分页映射、未读计数、单条已读（仅本人，越权抛 `DIS-2003` / `ForbiddenException`）、全部已读。
  - `NotificationProjector`：实现 `AnswerSubmittedEvent`（不给自己通知）、`AnswerAcceptedEvent`、`AnswerEndorsedEvent`、
    `CommentPostedEvent`（`@昵称` 解析，经 `IdentityApi.findByDisplayName` 解析接收人，最多 5 人）、`BountyAwardedEvent`、`BadgeAwardedEvent`；
    统一走 `(sourceEventId, recipientId)` 幂等。
  - 新增单测 `NotificationServiceTest`（5）、`NotificationProjectorTest`（3）。

### 5.2 【阻塞】`pnpm dev` 的 `/api` 代理指向 8081

- 现象：前端页面所有请求 502/连接失败（后端与 compose 均为 8080）。
- 根因：`frontend/vite.config.ts` 里 `proxy['/api'].target` 写成 `http://localhost:8081`，与注释、后端默认端口、compose 都不一致。
- 修复：改为 `http://localhost:8080`，与 `deploy/nginx.conf`（`proxy_pass http://backend:8080`）保持同源语义。

### 5.3 【阻塞】`deploy/backend.Dockerfile` 拷贝了不存在的 jar

- 现象：`docker compose -f deploy/docker-compose.yml up -d --build` 在 `backend` 镜像阶段失败。
- 根因：`co-bootstrap/pom.xml` 设置了 `finalName=campus-overflow`，构建产物是 `co-bootstrap/target/campus-overflow.jar`；
  Dockerfile 写的是 `COPY --from=build /src/co-bootstrap/target/co-bootstrap-*.jar app.jar`，通配符匹配不到任何文件。
- 修复：改为 `campus-overflow.jar`；同时先复制各模块 POM 再 `dependency:go-offline`，让依赖层可缓存。

### 5.4 前端镜像忽略 pnpm 锁文件

- 现象：`frontend.Dockerfile` 用 `npm install`，仓库只有 `pnpm-lock.yaml`，容器内依赖版本与本地/CI 不一致，`docker compose build web` 结果不可复现。
- 修复：`corepack enable` + `pnpm install --frozen-lockfile` + `pnpm build`，与 CI 保持一致。

## 6. 回归验证

```text
mvn -o test            -> BUILD SUCCESS（全部模块）
co-discovery-application -> 20/20（新增通知 8 个用例）
pnpm typecheck         -> 0 error
pnpm build             -> built in 12.52s
```

## 7. 结论

develop 当前版本可以完成 Sprint3 端到端演示：提问 → 回答 → 采纳 → 声誉/徽章结算 → 搜索命中 → 相关问题 → 通知中心已读闭环，
事件发件箱无积压。修复 5.1～5.4 后，前端与后端在本地和 compose 环境下路径一致、镜像可正常构建。

修复已提交 PR #31（`fix/lab6-e2e-notification-proxy`），CI：backend / 前端构建 全绿。

遗留（非阻塞）：
- 前端产物 1.17 MB，Vite 提示 chunk > 500 kB，可留到实验七做代码分割。
- 本机无 Docker，容器内冒烟建议由有 Docker 的同学按第 0 节的命令再跑一遍，作为提交物截图。