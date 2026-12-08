# 实验六 · develop 端到端联调记录（成员C）

- 分支：`develop`（PR #27 合并后的集成版本）+ 本 PR 的 4 个 e2e 阻塞修复
- 日期：2026-12-03
- 环境：Windows 11 / JDK 21 Temurin / Node 20 + pnpm 9.15 / **Docker Desktop 4.101.0（Engine 29.10.1，Compose v5.8.1）**

> 2026-12-07 部署统一调整：后端服务名 `backend` → `app`，前端网关 `web` → `nginx`，容器名 `co-app` / `co-nginx`；环境变量统一见 `deploy/.env.example`。以下记录保留调整前的实测输出。

## 1. docker compose 启动

```bash
docker compose -f deploy/docker-compose.yml up -d --build
docker compose -f deploy/docker-compose.yml ps
```

结果（4 个容器全部起来）：

```text
NAME         IMAGE                     STATUS                   PORTS
co-backend   campus-overflow-backend   Up (healthy)             0.0.0.0:8080->8080/tcp
co-mysql     mysql:8.0.39              Up (healthy)             0.0.0.0:3306->3306/tcp
co-redis     redis:7-alpine            Up (healthy)             0.0.0.0:6379->6379/tcp
co-web       campus-overflow-web       Up                       0.0.0.0:80->80/tcp
```

后端启动日志：

```text
Successfully applied 5 migrations to schema `campus_overflow`, now at version v202609010400
Tomcat started on port 8080 (http) with context path '/'
Started CampusOverflowApplication in 17.327 seconds
```

> 本机访问 Docker Hub 会被重置，构建前用可达的 registry mirror 预拉取并 `docker tag` 成
> `mysql:8.0.39 / redis:7-alpine / maven:3.9-eclipse-temurin-21 / eclipse-temurin:21-jre-alpine /
> node:20-alpine / nginx:1.27-alpine`，`docker-compose.yml` 本身仍使用标准镜像名。
> 有正常 Docker Hub 网络的机器直接 `up -d --build` 即可，无需这一步。

健康检查与入口：

```text
GET http://127.0.0.1/actuator/health   -> 200 {"status":"UP","groups":["liveness","readiness"]}
GET http://127.0.0.1/                   -> 200 index.html（SPA）
GET http://127.0.0.1/api/v1/auth/csrf   -> 200（nginx /api -> backend:8080 代理正常）
```

首屏渲染证据：[`evidence/compose-home.png`](./evidence/compose-home.png)（headless Edge 打开 `http://127.0.0.1/`，React 已挂载）。

## 2. compose 环境端到端用例（经 nginx 80 端口）

脚本：`scripts/lab6_e2e_frontend.ps1 -Base http://127.0.0.1`，结果 **11/11 PASS**：

| # | 场景 | 结果 |
|---|---|---|
| 1 | SPA 首屏 + CSRF 握手 | PASS |
| 2 | 注册/登录（Cookie 会话） | PASS |
| 3 | 发布问题（列表/详情数据源） | PASS |
| 4 | 问题列表可读 | PASS |
| 5 | 回答 + 采纳 | PASS |
| 6 | 搜索页命中（中文全文检索） | PASS |
| 7 | 相关问题侧栏 | PASS |
| 8 | 通知中心“被采纳”通知 | PASS |
| 9 | 未读红点 → 单条已读 | PASS（3 → 2） |
| 10 | 全部标记已读 | PASS（updated=2） |
| 11 | 个人声誉页数据 | PASS（reputation=15） |

后端直连 8080 的同套用例此前也已跑通 13/13（含徽章断言），两种入口行为一致。

## 3. 容器内数据库核对

```text
information_schema.tables = 20
flyway_schema_history:
  202609010001 platform init    1
  202609010100 identity init    1
  202609010200 qa init          1
  202609010300 reputation init  1
  202609010400 discovery init   1
outbox_event: total=9  pending=0  dead_letters=0
dis_notification=4
```

- 所有表由 Flyway 在空库中创建，`ddl-auto=none`。
- 发件箱无积压、无死信，说明 `OutboxFailureClassifier` 修复在容器环境同样生效。
- 通知按 `(source_event_id, recipient_id)` 去重，重放不会产生重复。

## 4. 本轮发现并修复的问题（PR #31）

### 4.1 【阻塞】通知中心接口全部抛 `UnsupportedOperationException`

- 现象：`GET /api/v1/notifications`、`/unread-count`、`POST /{id}/read`、`/read-all` 均 500。
- 根因：`NotificationService` 与 `NotificationProjector` 仍是 walking-skeleton 空实现。
- 修复：
  - `NotificationService`：分页映射、未读计数、单条已读（仅本人，越权 `ForbiddenException`）、全部已读。
  - `NotificationProjector`：新回答（不通知自己）、被采纳、教师认证、评论 `@昵称`（最多 5 人）、悬赏、徽章；统一幂等。
  - 新增 `NotificationServiceTest`(5)、`NotificationProjectorTest`(3)。

### 4.2 【阻塞】`pnpm dev` 的 `/api` 代理指向 8081

- 后端默认、compose、nginx 都是 8080；已改 `frontend/vite.config.ts` 为 8080。

### 4.3 【阻塞】`deploy/backend.Dockerfile` 拷贝了不存在的 jar

- `co-bootstrap` 的 `finalName=campus-overflow`，产物为 `campus-overflow.jar`；原 Dockerfile 匹配 `co-bootstrap-*.jar`，构建必失败。
- 已改为 `campus-overflow.jar`，并先复制各模块 POM 以复用依赖层缓存。

### 4.4 前端镜像忽略 pnpm 锁文件

- 原 `npm install` 忽略 `pnpm-lock.yaml`；已改为 `corepack enable` + `pnpm install --frozen-lockfile` + `pnpm build`，与 CI 一致。

## 5. 回归验证

```text
mvn -o test        -> BUILD SUCCESS（全部模块）
co-discovery-application -> 20/20（新增通知 8 个用例）
pnpm typecheck     -> 0 error
pnpm build         -> built in 7.46s（容器内）
docker compose build backend / web -> 成功
```

## 6. 结论

`develop` 当前版本可以通过 `docker compose up -d --build` 一键起来，并完成 Sprint3 端到端演示：
提问 → 回答 → 采纳 → 声誉/徽章结算 → 搜索命中 → 相关问题 → 通知中心已读闭环，发件箱无积压。
修复已提交 PR #31，CI（backend / 前端构建）全绿。

遗留（非阻塞）：前端产物 1.17 MB，Vite 提示 chunk > 500 kB，可留到实验七做代码分割。