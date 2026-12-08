# CampusOverflow Lab8 · 成员1 交付说明

> 分工：后端容器化负责人（多阶段 Dockerfile / 全栈编排 / 环境变量模板 / 生产配置 / 运维手册）
> 仓库：`campusoverflow-group`（develop 分支）
> 说明：本目录是给报告的交付副本，仓库中已同步落地同样的文件。

---

## 一、交付范围

| 任务 | 状态 | 交付物 |
|---|---|---|
| 创建 `deploy/` 目录与后端 Dockerfile | 已完成 | `deploy/backend.Dockerfile` |
| 全栈编排（app/mysql/redis/nginx/prometheus/grafana） | 已完成 | `deploy/docker-compose.yml` |
| 环境变量模板（含注释） | 已完成 | `deploy/.env.example` |
| 忽略本地密钥文件 | 已完成 | `.gitignore`（新增 `deploy/.env`） |
| 生产配置读环境变量、禁硬编码 | 已完成 | `backend/co-bootstrap/src/main/resources/application-prod.yml` |
| 运维手册 v1.0 | 已完成 | `docs/deploy/运维-manual-v1.0.md` |
| 构建上下文过滤（镜像瘦身） | 已完成 | `.dockerignore` |

---

## 二、文件清单

### 新建文件

| 文件 | 改动要点 |
|---|---|
| `deploy/backend.Dockerfile` | 两阶段：`maven:3.9-eclipse-temurin-21`（JDK21+Maven）编译 → **jlink 裁剪自定义 JRE（64MB）** → `debian:bookworm-slim` 运行；`USER 10001:10001` 非 root；`EXPOSE 8080`；`HEALTHCHECK curl /actuator/health`；`ENTRYPOINT exec java` 保证 PID 1 与优雅停机；Maven 本地仓库挂 BuildKit 缓存；镜像内无源码、无 JDK、无密钥 |
| `deploy/docker-compose.yml` | 6 个服务（`app`/`nginx`/`mysql`/`redis`/`prometheus`/`grafana`）；全部 `depends_on` 使用 `condition: service_healthy`；自定义 bridge 网络 `campus-overflow-net`；4 个具名数据卷；全部业务配置从 `.env` 注入；3306/6379 只绑 127.0.0.1 |
| `deploy/.env.example` | 9 个约定变量 + 中文注释（任务书要求"写好注释"），说明取值、生成方式与"禁止新增别名"；另注明 3 个框架/中间件强制变量（`CO_FIELD_KEY`、`COOKIE_SECURE`、`GRAFANA_PASSWORD`） |
| `.dockerignore` | 排除 `.git`、`node_modules`、`**/target`、`dist`、`.env*`、`docs` 等，构建上下文从数百 MB 降到几十 MB |
| `backend/co-bootstrap/src/main/resources/application-prod.yml` | prod profile：JDBC 由 `DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD` 拼装（无默认口令，缺失即失败）；Redis 由 `REDIS_HOST/REDIS_PORT/REDIS_PASSWORD`；连接池参数；`COOKIE_SECURE` 控制会话 Cookie；关闭 Swagger；`CO_FIELD_KEY` 强制注入 |
| `docs/deploy/运维-manual-v1.0.md` | 环境依赖、环境变量表、启停/日志、销毁、版本回滚（镜像/代码/数据库三种场景）、故障排查 5 类、Grafana 与告警、冒烟测试、安全基线 |
| `docs/deploy/后端镜像构建说明.md` | 多阶段与 jlink 裁剪原理、模块清单、构建命令、启动方式与验证、体积对比、常见构建/启动报错（任务书第 4 项"编写后端镜像构建说明"） |

### 修改文件

| 文件 | 改动要点 |
|---|---|
| `deploy/backend.Dockerfile` | 由旧版（builder 内 `COPY backend/...`、`apk add wget`）重写：补 `USER`、固定 UID/GID、`--chown`、缓存挂载、重试参数、健康检查、去掉多余安装；并把 runtime 改为 **jlink 裁剪 JRE + debian-slim**（任务书"镜像体积优化"要求） |
| `deploy/docker-compose.yml` | 已与 develop 的"部署约定"版本合并：保留成员3 的服务名 `app`/`nginx`、容器名 `co-*`、`x-app-environment` 锚点与监控 profile；补 app/nginx/prometheus/grafana 健康检查、`depends_on: service_healthy`、自定义网络 `co-net`、prometheus 数据卷、redis 口令与 3306/6379 仅绑回环；app 健康检查改用 `curl`（jlink 的 debian 运行镜像内没有 wget） |
| `.gitignore` | 新增 `deploy/.env`、`deploy/.env.*`，保留 `!deploy/.env.example` |
| `backend/co-bootstrap/src/main/resources/application.yml` | 把原文件末尾内联的 `--- prod` 段迁移到独立的 `application-prod.yml`（单一事实来源，避免两处 prod 配置漂移），其余键值不变 |

> 说明：本项目是多模块 Maven 工程，运行期配置只认 `co-bootstrap` 模块的 resources。
> 因此 `application-prod.yml` 放在 `backend/co-bootstrap/src/main/resources/`，
> 而不是任务书字面的 `backend/src/main/resources/`（该目录在本仓库不存在，放进去不会被 Spring 加载）。

---

## 三、关键设计决策（答辩/报告可直接引用）

1. **构建上下文 = 仓库根目录**
   `docker build -f deploy/backend.Dockerfile .`
   原因：本仓库是 Maven 多模块（父 POM 在 `backend/` 上层），且既有 CI（`.github/workflows/ci.yml`）用仓库根作为上下文；
   若改成 `./backend` 会让 CI 构建静默失败。任务书里的 `--dry-run` 并非 Docker 参数，等价的自检是 `docker build --check`。

2. **服务名严格按约定：`app` / `nginx`**
   develop 的"部署约定"（成员3）已统一服务名为 `app`/`nginx`，nginx 反代地址改为 `${BACKEND_URL}`（由 `nginx.conf.template` + envsubst 渲染），
   prometheus 采集目标也已是 `app:8080`，因此**不需要**网络别名兼容，全部走服务名。

3. **环境变量契约**
   业务配置只用 `DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD/REDIS_HOST/REDIS_PORT/REDIS_PASSWORD/BACKEND_URL`。
   MySQL 容器需要 `MYSQL_*`（官方镜像规定）、Grafana 需要 `GRAFANA_PASSWORD`、应用 prod 必须要有
   `CO_FIELD_KEY`——这些是框架/中间件强制项，已在运维手册中与业务变量区分，不是"自造别名"。

4. **MySQL root 口令**
   合并后沿用 develop 的 `MYSQL_ROOT_PASSWORD`（仅首次初始化数据卷时生效），日常运维统一用 `DB_USER/DB_PASSWORD`；
   健康检查改为 `mysqladmin ping -h 127.0.0.1 --silent`（不带凭据，口令不出现在命令行）。

5. **健康检查全部可落地**
   `app`：`curl -fsS /actuator/health/readiness`（jlink 运行镜像为 debian-slim，未装 wget）；
   `mysql`：`mysqladmin ping`；`redis`：`REDISCLI_AUTH=$$REDIS_PASSWORD redis-cli ping`（口令不进命令行）；
   `nginx`：busybox `wget`；`prometheus`/`grafana`：`wget || curl` 兜底。

6. **端口暴露收敛**
   `3306`/`6379` 绑定 `127.0.0.1`，只给本机调试；`8080`、`80`、`9090`、`3000` 对外。

7. **jlink 自定义 JRE（体积优化）**
   在 builder 阶段用 JDK 自带的 `jlink` 按运行所需模块裁剪：`--add-modules`（含 `java.management`、
   `java.naming`、`java.instrument`、`java.sql`、`java.desktop`、`jdk.crypto.ec`、`jdk.unsupported` 等）+ `--include-locales=en,zh`
   + `--strip-debug --strip-java-debug-attributes --no-*-files --compress=zip-6`。
   运行阶段 JRE 从 158MB 降到 **64MB**，镜像 `docker images` 从 446MB 降到 **394MB**（容器根文件系统 278MB→235MB）。
   注意：jlink 产物与 JDK 的 libc 绑定，glibc JDK 裁剪的 JRE 必须跑在 debian/ubuntu 类镜像上，不能直接丢进 alpine。

---

## 四、自检结果

见同目录 `evidence/自检输出.txt`（完整原始输出）、`evidence/自检输出-摘要.txt` 与 `evidence/lab8-selfcheck.png`（终端渲染图）。

| 检查项 | 命令 | 结果 |
|---|---|---|
| 文件生成 | `ls deploy/` | 9 个条目：`.env`/`.env.example`/`README.md`/`backend.Dockerfile`/`docker-compose.yml`/`frontend.Dockerfile`/`nginx.conf.template`/`prometheus.yml` |
| Dockerfile 静态检查 | `docker build --check -f deploy/backend.Dockerfile .` | `Check complete, no warnings found.` |
| 编排语法/变量解析 | `docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml config --quiet` | exit code 0 |
| 镜像构建 | `docker build -f deploy/backend.Dockerfile -t campus-overflow-backend:local .` | `BUILD SUCCESS`；镜像 `394MB`（jlink JRE 仅 `64MB`） |
| 独立运行 | 临时 MySQL/Redis + `docker run campus-overflow-backend:local` | `/actuator/health` → `HTTP 200`，`{"status":"UP"}`，启动 7.8s |
| 编排运行 | `docker compose up -d --build mysql redis app` | `co-app` / `co-mysql` / `co-redis` 全部 `(healthy)`；`/actuator/health` 200、`/actuator/health/readiness` 200 |
| 网关（nginx） | `docker compose build nginx` + `up -d nginx` | 镜像构建成功、`nginx -t` 通过；`proxy_pass http://app:8080`（envsubst 渲染成功）；首页 200、`/actuator/health` 200、SPA 深链 `/questions/1` 200 |
| Redis 口令 | `docker exec co-redis sh -c 'REDISCLI_AUTH=$REDIS_PASSWORD redis-cli ping'` | `PONG`（`--requirepass` 与后端 `spring.data.redis.password` 一致） |
| 非 root | `docker compose exec app id` | `uid=10001(app) gid=10001(app)`；容器 PID 1 为 `java` |
| Docker 级 HEALTHCHECK | `docker inspect --format '{{.State.Health.Status}}' <容器>` | `healthy`（wget 版与 curl 版两个镜像均实测，健康日志最后一条 `ExitCode:0`） |

> 说明：`docker build --dry-run` 不是 Docker 支持的参数（Docker 29 会报 `unknown flag: --dry-run`），
> Docker 提供的等价能力是 `docker build --check`（BuildKit 静态检查）。由于本项目构建上下文是仓库根目录，
> 命令末尾的路径是 `.` 而不是 `./backend`（详见第三节第 1 条）。
>
> 此外，仓库内 `deploy/.env` 已按**本地既有数据卷**的账号口令生成（`DB_PASSWORD=campus_dev_pwd`），
> 这样 `docker compose up -d` 能直接复用 lab6/7 的本地库，不会出现 `Access denied`。
> 新环境部署请改回强随机口令，或先 `docker compose down -v` 让 MySQL 重新初始化。

---

## 四之二、与 develop 的合并记录（2026-12-08）

PR 冲突文件：`deploy/.env.example`、`deploy/docker-compose.yml`。其余文件（`nginx.conf` → `nginx.conf.template` 重命名、`frontend.Dockerfile`、`prometheus.yml`、CI、前端代码）由 Git 自动合并，**未手工改动**。

解决原则：**以 develop 的部署约定为基线，只叠加成员1 的增强，不动别人的文件**。

| 项 | 处理 |
|---|---|
| 服务名 / 容器名 | 采用 develop：`app`/`nginx`、`co-app`/`co-nginx`/`co-mysql`/`co-redis` |
| 网关反代 | 采用 develop：`nginx.conf.template` + `${BACKEND_URL}`（envsubst 渲染），未改模板 |
| 监控 | 采用 develop：`--profile observability` 才启动 prometheus/grafana |
| 变量命名 | 对齐 develop：`BACKEND_URL`（原 `BACKEND_API_URL`）、`GRAFANA_PASSWORD`（原 `GRAFANA_ADMIN_PASSWORD`）；新增 `REDIS_PASSWORD` |
| 成员1 增强（保留） | 全部健康检查、`depends_on: service_healthy`、自定义网络 `co-net`、`prometheus-data` 卷、redis `--requirepass`、3306/6379 只绑 `127.0.0.1`、`restart: unless-stopped` |
| 必要的兼容改动 | app 健康检查 `wget` → `curl`（jlink 运行镜像为 debian-slim，未装 wget）；`application.yml` 增加一行 `password: ${REDIS_PASSWORD:}`，否则 dev profile 连不上带口令的 Redis |

合并后实测：`docker compose config --quiet` exit 0；`co-app`/`co-mysql`/`co-redis`/`co-nginx` 全部 `(healthy)`；
`/actuator/health` 与 `/actuator/health/readiness` 均 200；Redis `PING` → `PONG`；
nginx 构建成功、`nginx -t` 通过、`proxy_pass http://app:8080`，首页/健康检查/SPA 深链均 200。
prometheus/grafana 属于 `--profile observability`，本机未拉取镜像启动（成员5 负责验证）。

---

## 五、其他成员剩余任务

| 成员 | 任务 | 依赖/注意 |
|---|---|---|
| 成员2（前端容器化与网关） | 已合并 develop 版本（`node:20-alpine` 构建 → `nginx:1.27-alpine`，`nginx.conf.template` + `${BACKEND_URL}` 渲染）；剩余：补一份"前端镜像本地构建成功 + 页面/路由刷新 200"的验证记录 | 合并后用 `docker compose build nginx` 实测；若要改反代目标只改 `.env` 的 `BACKEND_URL`，不要改模板 |
| 成员3（全栈编排） | 以本次 `deploy/docker-compose.yml` 为基线复核：依赖顺序、健康检查、卷、网络、`.env.example`；如需补充 Grafana 数据源/面板 provisioning 的挂载，在本文件追加 | 分工表里编排归成员3，本次按用户分工由成员1 先落地，避免重复提交冲突 |
| 成员4（CI/CD） | `.github/workflows/ci.yml`：在 `build/test/sonar` 后扩展镜像构建并推送（`docker build -f deploy/backend.Dockerfile .` 用仓库根上下文）；新增 SSH 部署 Job 执行 `docker compose pull && up -d`；部署后跑冒烟测试（`/actuator/health` 期望 200）；服务器地址/仓库凭据放 `secrets` | 现有 `images` Job 已是仓库根上下文，可直接加 tag/push；不要把 `.env` 传进仓库 |
| 成员5（监控与验收） | `deploy/prometheus.yml`：target 改为 `app:8080`；Grafana Dashboard（≥5 指标）、告警规则（p95>1s、5xx>5%、outbox 积压>100）；按《运维手册》执行上线验收并回收反馈 | 我已在编排中挂载 `deploy/prometheus.yml` 与 `prometheus-data` 卷，并开启 `--web.enable-lifecycle` |

---

## 六、本实验需要规避的陷阱

1. **服务名不统一**：编排里叫 `app`，`nginx.conf`/`prometheus.yml` 里写 `backend` → 502 / Targets DOWN。合并后已统一为 `app`（`BACKEND_URL=http://app:8080`、prometheus target `app:8080`），不需要网络别名。
2. **环境变量改名**：`MYSQL_HOST`、`REDIS_PWD` 之类自造名字会让 `application-prod.yml` 取不到值，启动即 `Could not resolve placeholder`。
3. **`depends_on` 只写列表**：只保证容器"启动顺序"，不保证"服务可用"；必须 `condition: service_healthy`，否则应用启动时数据库还没起来，容器反复重启。
4. **数据卷里的旧账号**：`MYSQL_USER/MYSQL_PASSWORD` 只在首次初始化生效；改了 `.env` 但复用了旧卷 → `Access denied`。要么改库里的口令，要么 `down -v` 重建（会丢数据）。
5. **容器以 root 运行**：不写 `USER`、`COPY` 后文件属主是 root，验收直接不通过；Alpine 需 `addgroup -S -g 10001` + `adduser -S -u 10001` + `COPY --chown`。
6. **精简镜像里没有健康检查工具**：健康检查写了 `curl` 但镜像没装 → 永远 unhealthy。jlink 运行镜像基于 debian-slim，已显式安装 `curl ca-certificates`；第三方镜像用 `wget || curl` 兜底。
7. **`${VAR}` 与 `$$` 混淆**：compose 会先做变量插值，健康检查里想用容器内变量必须写 `$$REDIS_PASSWORD`。
8. **口令写进命令行**：`redis-cli -a xxx` 会出现在 `ps`/日志里；用 `REDISCLI_AUTH` 环境变量。
9. **构建上下文与 CI 不一致**：本地 `./backend` 能过、CI 用仓库根就失败；一个仓库只有一种上下文。
10. **缺少 `.dockerignore`**：`node_modules`、`target` 进上下文，构建慢、镜像大、缓存全失效。
11. **`COOKIE_SECURE=true` 却用 HTTP 访问**：浏览器不回传 SESSION，表现为"登录成功但立刻变未登录"。
12. **`docker compose down -v` 误伤**：这条命令会删数据卷；生产升级只允许 `down`，销毁前必须先 `mysqldump`。
13. **回滚时回退数据库迁移**：Flyway 社区版无 undo，已执行的迁移不要回滚；迁移要向前兼容（先加列/表，下版本再删）。
14. **硬编码密钥**：`.env` 不进 Git，CI 用 Secrets；本次已同时做 `.gitignore` 与 `.dockerignore` 双保险。
15. **端口冲突**：本机 MySQL/Redis 占着 3306/6379 时编排起不来；启动前用 `ss -lntp` / `Get-NetTCPConnection` 检查。
16. **时区不统一**：MySQL `--default-time-zone=+00:00`、JVM `-Duser.timezone=UTC`、JDBC `connectionTimeZone=UTC` 三处要一致，否则时间字段漂移。

---

## 七、常用命令速查

```bash
# 首次部署
cp deploy/.env.example deploy/.env && vi deploy/.env
docker compose -f deploy/docker-compose.yml up -d --build

# 状态 / 日志
docker compose -f deploy/docker-compose.yml ps
docker compose -f deploy/docker-compose.yml logs -f --tail=200 app

# 冒烟
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/actuator/health
curl -s -o /dev/null -w '%{http_code}\n' http://localhost/

# 停止 / 销毁
docker compose -f deploy/docker-compose.yml down
docker compose -f deploy/docker-compose.yml down -v     # 连数据卷一起删，慎用
```
