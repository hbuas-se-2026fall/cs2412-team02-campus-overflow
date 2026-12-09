# CampusOverflow 运维手册 v1.0

> 适用版本：Lab8 容器化部署版本（后端 `campus-overflow-backend:local` / 网关 `campus-overflow-nginx:local`）
> 编写：成员1（容器化与部署负责人）　维护：CampusOverflow 团队
> 配套文件：`deploy/backend.Dockerfile`、`deploy/docker-compose.yml`、`deploy/.env.example`

---

## 1. 环境依赖

| 依赖 | 最低版本 | 推荐版本 | 校验命令 | 说明 |
|---|---|---|---|---|
| Docker Engine | 20.10 | 24.0+ | `docker --version` | 需支持 BuildKit（多阶段构建、`COPY --chown`） |
| Docker Compose | v2.20 | v2.24+ | `docker compose version` | **必须 v2 插件形式**（`docker compose`，不是 `docker-compose`）；`depends_on.condition: service_healthy` 与 `start_period` 需要 v2 |
| 操作系统 | 任意 x86_64/arm64 Linux 发行版 | Ubuntu 22.04 / Debian 12 | `uname -a` | 开发机可用 Docker Desktop（Windows/macOS） |
| 硬件 | 2 核 / 4 GB / 20 GB 磁盘 | 4 核 / 8 GB | `docker info` | 全栈 6 个容器：MySQL 约 400 MB、Grafana 约 300 MB，构建阶段还需 Maven 缓存空间 |
| 网络 | 可访问 Docker Hub（或已配置镜像加速） | — | `docker pull hello-world` | 首次构建/启动需拉取基础镜像 |

端口占用前置检查（被占用会导致启动失败）：

```bash
# Linux / macOS
ss -lntp | grep -E ':(80|3000|3306|6379|8080|9090)\b'
# Windows PowerShell
Get-NetTCPConnection -State Listen -LocalPort 80,3000,3306,6379,8080,9090 -ErrorAction SilentlyContinue
```

端口规划：`80` Nginx 网关、`8080` 后端、`3306` MySQL、`6379` Redis、`9090` Prometheus、`3000` Grafana。
其中 `3306` / `6379` 只绑定 `127.0.0.1`（仅本机调试可用），不暴露到局域网。

---

## 2. 部署物与目录约定

```
CampusOverflow/
├── deploy/
│   ├── backend.Dockerfile     # 后端多阶段构建（JDK21+Maven → JRE，非 root 运行）  ← 成员1
│   ├── docker-compose.yml     # 全栈编排：app/mysql/redis/nginx/prometheus/grafana  ← 成员1
│   ├── .env.example           # 环境变量模板（可提交）                              ← 成员1
│   ├── .env                   # 真实口令（已被 .gitignore 忽略，绝不提交）
│   ├── frontend.Dockerfile    # 前端镜像                                            ← 成员2
│   ├── nginx.conf.template             # SPA 回退 + /api 反向代理                            ← 成员2
│   └── prometheus.yml         # 采集配置                                            ← 成员5
├── backend/co-bootstrap/src/main/resources/
│   ├── application.yml        # 公共配置（默认 dev）
│   └── application-prod.yml   # 生产配置，全部读环境变量                            ← 成员1
└── docs/deploy/运维-manual-v1.0.md   # 本手册
```

> 说明：本项目是多模块 Maven 工程，运行期配置文件位于 `co-bootstrap` 模块（`backend/co-bootstrap/src/main/resources/`）。
> `backend/src/main/resources/` 在本仓库并不存在，放在那里不会被 Spring 加载，故 `application-prod.yml` 落在 `co-bootstrap` 模块中。

服务名与镜像（服务名是容器间互访的 DNS 名称，**不要改**）：

| 服务名 | 镜像 | 容器内端口 | 对外端口 | 作用 |
|---|---|---|---|---|
| `app` | `campus-overflow-backend:local` | 8080 | 8080 | Spring Boot 后端（prod profile） |
| `nginx` | `campus-overflow-nginx:local` | 80 | 80 | 静态资源 + `/api` 反向代理 |
| `mysql` | `mysql:8.0.39` | 3306 | 127.0.0.1:3306 | 业务数据库 |
| `redis` | `redis:7-alpine` | 6379 | 127.0.0.1:6379 | 会话 / 缓存 / 限流 |
| `prometheus` | `prom/prometheus:v2.54.1` | 9090 | 9090 | 指标采集 |
| `grafana` | `grafana/grafana:11.2.0` | 3000 | 3000 | 可视化面板 |

---

## 3. 环境变量说明

全部变量集中在 `deploy/.env`（由 `deploy/.env.example` 复制而来），由 `docker-compose.yml` 注入容器。
**变量名是前后端、编排、文档三方共同的契约，禁止改名或新增别名。**

| 变量名 | 含义 | 必填 | 示例 | 消费方 |
|---|---|---|---|---|
| `DB_HOST` | MySQL 地址（compose 内为服务名） | 是 | `mysql` | 后端 `spring.datasource.url` |
| `DB_PORT` | MySQL 端口 | 是 | `3306` | 同上 |
| `DB_NAME` | 业务库库名 | 是 | `campus_overflow` | 后端 JDBC + MySQL 初始化建库 |
| `DB_USER` | 业务访问账号 | 是 | `campus` | 后端 JDBC + MySQL 初始化建号 |
| `DB_PASSWORD` | 业务账号口令 | 是 | 随机强口令 | 后端 JDBC + MySQL 初始化建号 |
| `REDIS_HOST` | Redis 地址 | 是 | `redis` | 后端 `spring.data.redis.host` |
| `REDIS_PORT` | Redis 端口 | 是 | `6379` | 后端 `spring.data.redis.port` |
| `REDIS_PASSWORD` | Redis 口令 | 是 | 随机强口令 | 后端连接 + `redis-server --requirepass` |
| `BACKEND_URL` | 网关反代的后端地址 | 是 | `http://app:8080` | Nginx |

以下变量不属于上面 9 个业务变量，但 compose / 中间件需要：

| 变量名 | 含义 | 说明 |
|---|---|---|
| `CO_FIELD_KEY` | 敏感字段（邮箱等）AES-256-GCM 密钥，Base64 的 32 字节 | prod profile **强制**，缺失则应用启动失败；更换后历史数据无法解密，务必妥善备份 |
| `COOKIE_SECURE` | 会话 Cookie 是否仅走 HTTPS | HTTP 部署必须 `false`，否则登录后 Cookie 不回传（表现为"登录即掉线"）；接入 HTTPS 后改 `true` |
| `GRAFANA_PASSWORD` | Grafana admin 口令 | 仅 `--profile observability` 启动监控时使用 |
| `SERVER_PORT` | 后端监听端口 | 默认 `8080`，compose 内固定为 8080 |
| `SPRING_PROFILES_ACTIVE` | 后端 profile | `dev,demo`＝本地演示（默认，自动导入演示数据）；`prod`＝读取 `application-prod.yml`，变量缺失即启动失败 |
| `MYSQL_ROOT_PASSWORD` | MySQL root 口令 | 仅首次初始化数据卷时生效，之后改 `.env` 不会改库里的口令 |

生成密钥：

```bash
cp deploy/.env.example deploy/.env
# 数据库 / Redis / Grafana 口令
openssl rand -base64 24      # 三个口令各生成一次
# CO_FIELD_KEY（必须是 Base64 编码的 32 字节）
openssl rand -base64 32
```

安全约定：

1. `deploy/.env` 已被根 `.gitignore` 忽略，**禁止** `git add -f`；可在 CI 中用 Secrets 注入同名变量。
2. 仓库内任何文件（Dockerfile、compose、yml、脚本）都不允许出现明文口令。
3. 校验 compose 实际读到的变量：`docker compose -f deploy/docker-compose.yml config | grep -A3 environment`。

---

## 4. 首次部署

```bash
# 0) 在仓库根目录执行
cd CampusOverflow

# 1) 准备环境变量（首次）
cp deploy/.env.example deploy/.env
vi deploy/.env            # 替换所有 change_me_*，生成随机口令

# 2) 校验编排文件与环境变量（不启动容器）
docker compose -f deploy/docker-compose.yml config >/dev/null && echo "compose 语法 OK"

# 3) 构建镜像并后台启动（首次构建约 3~8 分钟，取决于网络与 Maven 缓存）
#    只起业务链路（app / nginx / mysql / redis）：
docker compose -f deploy/docker-compose.yml up -d --build
#    连监控（prometheus + grafana）一起起，需要显式指定 profile：
docker compose -f deploy/docker-compose.yml --profile observability up -d --build

# 4) 查看编排状态：所有服务应为 running / healthy
docker compose -f deploy/docker-compose.yml ps

# 5) 等待健康（ready 状态由 app 的 healthcheck 决定，最多 2~3 分钟）
docker compose -f deploy/docker-compose.yml ps --format 'table {{.Name}}\t{{.Status}}'
```

预期结果：

```
NAME                 STATUS
co-app          Up (healthy)
co-nginx        Up (healthy)
co-mysql        Up (healthy)
co-redis        Up (healthy)
co-prometheus   Up (healthy)
co-grafana      Up (healthy)
```

启动顺序由健康检查保证：`mysql`/`redis` 健康 → `app` 启动并健康 → `nginx`、`prometheus` 启动 → `grafana` 启动。

镜像构建期间会执行：

1. builder 阶段：`mvn -DskipTests package`（`package` 不触发 `verify`，因此不跑覆盖率门禁与集成测试）；
2. runtime 阶段：只拷贝 `co-bootstrap/target/campus-overflow.jar` 到 `/app/app.jar`，以 UID 10001 运行。

---

## 5. 日常运维命令

所有命令都在仓库根目录执行；`dc` 是下面这个别名的简写，便于阅读：

```bash
alias dc='docker compose -f deploy/docker-compose.yml'
```

| 场景 | 命令 |
|---|---|
| 后台启动（不重建镜像） | `dc up -d` |
| 启动并重建镜像 | `dc up -d --build` |
| 查看全部服务状态 | `dc ps` |
| 查看某服务状态 | `dc ps app` |
| 实时查看后端日志 | `dc logs -f --tail=200 app` |
| 查看全部日志 | `dc logs -f --tail=100` |
| 只看最近 500 行并落盘 | `dc logs --tail=500 app > /tmp/app.log` |
| 重启单个服务 | `dc restart app` |
| 重建并重启单个服务 | `dc up -d --build --no-deps app` |
| 进入后端容器（只读排查） | `dc exec app sh` |
| 查看容器内进程与用户 | `dc exec app id`（应为 `uid=10001(app)`） |
| 查看容器资源占用 | `docker stats --no-stream` |
| 查看镜像体积 | `docker images \| grep campus-overflow` |
| 停掉某个服务 | `dc stop app` |
| 手动触发健康检查 | `dc exec app wget -qO- http://127.0.0.1:8080/actuator/health` |

日志已经在容器内输出到 stdout，`docker compose logs` 即可；如需长期留存，在宿主机配置 Docker 的
`json-file` 轮转（`/etc/docker/daemon.json` 中 `max-size: "50m"`, `max-file: "5"`）。

---

## 6. 停止服务与完全销毁

### 6.1 停止（保留数据，可随时再启动）

```bash
# 停止并删除容器，保留网络与数据卷
docker compose -f deploy/docker-compose.yml down
```

### 6.2 完全销毁（**连数据一起删除**，不可恢复）

```bash
# 0) 先备份数据库（强烈建议，见 6.3）
docker compose -f deploy/docker-compose.yml exec -T mysql \
  sh -c 'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' > backup-$(date +%F-%H%M).sql

# 1) 删除容器 + 网络 + 数据卷
docker compose -f deploy/docker-compose.yml down -v

# 2) 可选：删除本地镜像
docker rmi campus-overflow-backend:local campus-overflow-nginx:local

# 3) 确认卷已删除（应无 campus-overflow_ 开头的卷）
docker volume ls | grep campus-overflow
```

> `down -v` 会删除 `mysql-data`、`redis-data`、`prometheus-data`、`grafana-data` 四个卷，
> 升级/重装环境前务必先按 6.3 备份，或在执行前确认这是测试环境。

### 6.3 备份与恢复（MySQL）

```bash
# 备份（导出为纯 SQL）
docker compose -f deploy/docker-compose.yml exec -T mysql \
  sh -c 'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" --single-transaction --routines \
         "$MYSQL_DATABASE"' > backup.sql

# 恢复（先确认应用已停止写入）
docker compose -f deploy/docker-compose.yml stop app
docker compose -f deploy/docker-compose.yml exec -T mysql \
  sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < backup.sql
docker compose -f deploy/docker-compose.yml start app
```

---

## 7. 版本回滚

### 7.1 回滚原则

1. **镜像不可变**：每次发布打唯一 tag（推荐 `git describe --tags` 或 40 位短 SHA），禁止只用 `latest` 上线。
2. **数据库迁移只向前兼容**：本项目表结构由 Flyway 管理（`spring.jpa.hibernate.ddl-auto=none`），
   回滚应用版本时**不要**回滚已执行的迁移脚本；新版本迁移必须与旧版本代码兼容（先加列/加表，下个版本再删旧列）。
3. **回滚前先留证据**：保存故障版本的镜像 tag、`docker compose logs`、`/actuator/health` 响应。

### 7.2 场景 A：仅回滚应用镜像（数据库无需变更，最快，1~3 分钟）

```bash
# 1) 查看可用版本
docker images | grep campus-overflow-backend

# 2) 指定旧版本镜像覆盖 compose 中的 image（不改动仓库文件）
export BACKEND_IMAGE=campus-overflow-backend:<old-tag>
docker compose -f deploy/docker-compose.yml up -d --no-build --no-deps app

# 若镜像来自镜像仓库（成员4 的流水线推送），先拉取再覆盖：
# docker pull <registry>/campus-overflow-backend:<old-tag>
# docker tag <registry>/campus-overflow-backend:<old-tag> campus-overflow-backend:local
```

> 更规范的做法是维护一份 `deploy/docker-compose.override.yml`，写入 `services.app.image: <old-tag>`，
> 用 `docker compose -f deploy/docker-compose.yml -f deploy/docker-compose.override.yml up -d` 生效。

### 7.3 场景 B：回滚代码并重建（需要重新构建镜像）

```bash
# 1) 找到上一个可用版本
git log --oneline -10
git tag -l 'v*' | sort -V | tail -5

# 2) 切到稳定版本（生产环境用 tag 或发布分支，不要切到未验证的提交）
git fetch --tags
git checkout v1.2.0          # 或 git checkout <commit-sha>

# 3) 重建并替换后端（仅后端，不动数据库与网关）
docker compose -f deploy/docker-compose.yml up -d --build --no-deps app

# 4) 验证
docker compose -f deploy/docker-compose.yml ps app
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/actuator/health
```

### 7.4 场景 C：数据库需要一并回退（破坏性，谨慎）

Flyway 社区版不支持自动 undo。正确做法：

```bash
# 1) 停止写入
docker compose -f deploy/docker-compose.yml stop app

# 2) 从发布前备份恢复（见 6.3）
docker compose -f deploy/docker-compose.yml exec -T mysql \
  sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < backup-before-release.sql

# 3) 启动旧版本应用
docker compose -f deploy/docker-compose.yml up -d --no-build app
```

> 若无备份，则按"向后兼容迁移"策略处理：只回滚应用、保留新表结构，由应用忽略新增列/表。

### 7.5 回滚后检查清单

- [ ] `dc ps` 六个服务全部 `healthy`
- [ ] `/actuator/health` 返回 200 且 `status=UP`
- [ ] 网关首页 200、前端路由刷新无 404
- [ ] 登录一次，确认会话可保持（`COOKIE_SECURE` 与访问协议一致）
- [ ] `co_outbox_backlog` 未持续增长
- [ ] 在发布记录中登记：回滚版本、原因、时间、验证人

---

## 8. 故障排查清单

> 通用起手式：`dc ps` → `dc logs --tail=200 <service>` → 直连容器内端口验证（绕过网关）。

### 8.1 页面 404 / 白屏

| 可能原因 | 验证方法 | 处理 |
|---|---|---|
| 前端镜像没构建出静态资源 | `dc exec nginx ls /usr/share/nginx/html` | 无 `index.html` → 重建：`dc build --no-cache nginx && dc up -d nginx` |
| SPA 路由刷新 404 | 直接访问 `http://localhost/questions/1` | `nginx.conf.template` 需 `try_files $uri $uri/ /index.html;`（成员2 负责） |
| 请求打到错误端口 | `curl -I http://localhost/` | 确认 `nginx` 发布了 80 端口：`dc ps nginx` |
| `/api` 请求 404 | `curl -i http://localhost/api/v1/...` | 反代 `proxy_pass` 不能写成带尾部 `/` 的形式，否则会丢掉 `/api` 前缀；目标应为 `http://app:8080` 或 `${BACKEND_URL}` |
| 后端上下文路径变化 | `dc logs nginx \| grep -i "no resolver\|connect() failed"` | 统一用 `BACKEND_URL` 配置，不改代码 |

```bash
# 三层定位：容器内 → 网关 → 宿主机
dc exec nginx wget -qO- http://127.0.0.1/ | head -5
dc exec nginx wget -qO- http://app:8080/actuator/health
curl -s -o /dev/null -w '%{http_code}\n' http://localhost/
```

### 8.2 数据库连接失败（`Communications link failure` / `Access denied`）

| 症状 | 排查 | 处理 |
|---|---|---|
| 应用反复重启，日志 `Communications link failure` | `dc ps mysql` 是否 healthy；`dc logs mysql` 是否还在初始化 | 等初始化完成；若持续失败，检查 `DB_HOST=mysql` 是否被 `.env` 改错 |
| `Access denied for user 'campus'@'...'` | `dc exec mysql sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -e "select 1"'` | `DB_USER`/`DB_PASSWORD` 与其他服务不一致，或改过 `.env` 但数据卷里还是旧口令（MySQL 只在**首次**初始化时创建账号） |
| `Unknown database 'campus_overflow'` | `dc exec mysql sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -e "show databases"'` | 库名与 `DB_NAME` 不一致；或数据卷是旧环境的空库 |
| 连接超时 | `dc exec app sh -c 'nc -zv mysql 3306'`（alpine 无 nc 时用 `wget -qO- telnet://mysql:3306`） | 确认两容器在 `campus-overflow-net` 网络内：`docker network inspect campus-overflow-net` |
| 改了账号口令后仍连不上 | — | 账号在卷中已存在，需手工改：`dc exec mysql sh -c 'mysql -uroot ...'` 或重建卷（仅测试环境） |

> root 口令由 `MYSQL_RANDOM_ROOT_PASSWORD=yes` 随机生成，可在首次启动日志中查看：
> `dc logs mysql | grep -i "GENERATED ROOT PASSWORD"`。日常运维请使用 `DB_USER`。

### 8.3 发件箱（Outbox）积压

判定：Grafana 面板 `co_outbox_backlog` 持续 > 100，或 `co_outbox_dead_letters` > 0。

```bash
# 1) 看积压与死信（在 mysql 容器内执行）
dc exec mysql sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" \
  -e "SELECT status, COUNT(*) FROM outbox_event GROUP BY status;"'

# 2) 看 worker 日志
dc logs --tail=300 app | grep -iE "outbox|dead.?letter|retry"

# 3) 看依赖是否健康（Redis 挂了会导致消费卡住）
dc exec app wget -qO- http://127.0.0.1:8080/actuator/health
```

处理顺序：

1. 依赖故障（MySQL/Redis 慢或不可用）→ 先恢复依赖，积压会自动消化；
2. 消费逻辑异常（日志出现重复堆栈）→ 回滚到上一版本（第 7 节）；
3. 单条毒消息导致反复重试 → 定位 `outbox_event` 中 `attempts` 达到上限的记录，
   修正数据后把 `status` 置回待投递（**需先在测试环境验证 SQL**）；
4. 禁止直接 `TRUNCATE outbox_event`，会丢事件导致下游数据不一致。

### 8.4 Prometheus 无指标 / Targets DOWN

```bash
# 1) 后端是否真的暴露了指标
dc exec app wget -qO- http://127.0.0.1:8080/actuator/prometheus | head -20

# 2) 采集目标状态
curl -s http://localhost:9090/api/v1/targets | head -c 800
# 或浏览器打开 http://<host>:9090/targets 查看 State=UP/DOWN 与 Last Error
```

| 现象 | 原因 | 处理 |
|---|---|---|
| Targets 里出现 `backend:8080` 且 DOWN | `prometheus.yml` 用的是旧服务名，而编排里的服务名是 `app` | 让成员5 把 target 改成 `app:8080`（当前 compose 为 `app` 配置了 `backend` 网络别名做兼容，别名存在时应能解析；仍 DOWN 则检查别名） |
| `connection refused` | 后端未就绪或端口不同 | 确认 app `healthy` 且端口 8080 |
| 404 on `/actuator/prometheus` | 未引入 `micrometer-registry-prometheus` 或未暴露端点 | 依赖已在 `co-bootstrap/pom.xml`；检查 `management.endpoints.web.exposure.include` 是否含 `prometheus` |
| 指标为空但 Targets UP | 应用刚启动，计数器尚未产生样本 | 访问几次业务接口后观察；`jvm_*` 类指标应立即有值 |
| 改了 `prometheus.yml` 不生效 | 配置未热加载 | `curl -X POST http://localhost:9090/-/reload`（compose 已开 `--web.enable-lifecycle`）或 `dc restart prometheus` |

### 8.5 应用启动失败（容器不断重启 / Exit Code 1）

```bash
dc ps app
dc logs --tail=300 app
docker inspect --format '{{.State.ExitCode}} {{.State.OOMKilled}}' $(dc ps -q app)
```

| 日志关键字 | 原因 | 处理 |
|---|---|---|
| `Could not resolve placeholder 'DB_PASSWORD'` / `'CO_FIELD_KEY'` | `.env` 缺变量或没被 compose 读到 | 补齐 `deploy/.env`；用 `dc config` 核对；prod profile 故意不设默认值（快速失败） |
| `Access denied` / `Communications link failure` | 见 8.2 | 见 8.2 |
| `FlywayValidateException` / `checksum mismatch` | 迁移脚本被改动或库中已有不一致记录 | 恢复脚本原样；确需修正时用 `flyway repair`（先备份） |
| `InvalidKeyException` / `field-key` 相关 | `CO_FIELD_KEY` 不是 Base64 的 32 字节 | `openssl rand -base64 32` 重新生成；注意更换后旧加密数据不可解 |
| `Port 8080 was already in use` | 宿主机端口被占用 | 释放端口或改映射 |
| `OOMKilled: true` | 容器内存不足 | 提高 Docker 内存上限；`JAVA_OPTS` 已用 `MaxRAMPercentage=75` 自适应 |
| `exec format error` | 镜像架构与宿主机不符（Apple Silicon 常见） | 构建时加 `--platform=linux/amd64` |

排查完仍无法启动时的兜底：

```bash
# 用一次性容器进镜像手动跑，看真实报错（绕过 compose 的 restart 策略）
docker run --rm -it --entrypoint sh campus-overflow-backend:local
# 容器内
ls -l /app && id && java -version
```

---

## 9. 监控与告警

| 组件 | 地址 | 账号 |
|---|---|---|
| Grafana | `http://<服务器IP>:3000` | `admin` / `.env` 中的 `GRAFANA_PASSWORD`（首次登录后立即改密） |
| Prometheus | `http://<服务器IP>:9090` | 无鉴权（仅内网开放；公网部署须加反代认证） |
| 后端健康 | `http://<服务器IP>:8080/actuator/health` | 无 |
| 网关 | `http://<服务器IP>/` | 无 |

Prometheus 数据源在 Grafana 中的填法：`http://prometheus:9090`（同一网络内用服务名访问），
Dashboard 由成员5 导入（至少 5 个核心指标：接口耗时 P95、错误率/5xx、QPS、JVM 堆、发件箱积压）。

告警（规则文件由成员5 提供，本节为阈值口径）：

| 告警 | 表达式（口径） | 阈值 | 处理 |
|---|---|---|---|
| 接口 P95 过慢 | `histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket[5m])) by (le))` | > 1s 持续 5 分钟 | 查慢 SQL / 线程池 / 依赖延迟 |
| 5xx 错误率过高 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / sum(rate(http_server_requests_seconds_count[5m]))` | > 5% 持续 5 分钟 | 看 `dc logs app` 堆栈，必要时回滚 |
| 发件箱积压 | `co_outbox_backlog` | > 100 持续 5 分钟 | 见 8.3 |
| 死信事件 | `co_outbox_dead_letters` | > 0 | 立即人工介入（数据一致性风险） |
| 实例不可用 | `up{job="campus-overflow"}` | == 0 持续 2 分钟 | 见 8.5 |

告警通知渠道由成员5 在 Grafana 中配置（邮件/Webhook）；值班处理流程：确认告警 → 定位 → 按本手册对应章节处置 → 在发布群同步。

---

## 10. 上线冒烟测试

上线（含每次回滚）后 5 分钟内必须完成以下检查，全部通过才算发布成功。

### 10.1 后端直连健康检查（验收口径：HTTP 200 + `status=UP`）

```bash
# 只取状态码：期望 200
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/actuator/health

# 取响应体：期望 {"status":"UP", ...}
curl -s http://localhost:8080/actuator/health

# 容器内自检（绕开宿主机端口映射，验证应用本身）
docker compose -f deploy/docker-compose.yml exec -T app \
  wget -qO- http://127.0.0.1:8080/actuator/health
```

成功判据：

- HTTP 状态码 `200`（不是 000/502/503）；
- 响应体 `"status":"UP"`；
- 若返回 `503`，说明 DB/Redis 至少一个 `DOWN`，按 8.2 处理。

### 10.2 网关链路

```bash
# 首页：期望 200
curl -s -o /dev/null -w '%{http_code}\n' http://localhost/
# 经网关访问健康检查：期望 200
curl -s -o /dev/null -w '%{http_code}\n' http://localhost/actuator/health
# SPA 深链刷新：期望 200（不是 404）
curl -s -o /dev/null -w '%{http_code}\n' http://localhost/questions/1
```

### 10.3 一键冒烟脚本（可直接贴到流水线）

```bash
#!/usr/bin/env bash
# 上线冒烟：任意一项失败即退出非 0，供 CI 部署 Job 调用
set -euo pipefail
BASE=${BASE:-http://localhost:8080}
NGINX=${NGINX:-http://localhost}

code=$(curl -s -o /tmp/health.json -w '%{http_code}' "$BASE/actuator/health")
[ "$code" = "200" ] || { echo "FAIL health http=$code"; cat /tmp/health.json; exit 1; }
grep -q '"status":"UP"' /tmp/health.json || { echo "FAIL health not UP"; cat /tmp/health.json; exit 1; }

[ "$(curl -s -o /dev/null -w '%{http_code}' "$NGINX/")" = "200" ] || { echo "FAIL nginx index"; exit 1; }
[ "$(curl -s -o /dev/null -w '%{http_code}' "$NGINX/questions/1")" = "200" ] || { echo "FAIL spa deep link"; exit 1; }

echo "SMOKE OK"
```

### 10.4 容器安全与体积检查（验收项）

```bash
# 非 root：期望 uid=10001(app) gid=10001(app)
docker compose -f deploy/docker-compose.yml exec -T app id
# 不能以 root 运行（下面应为空）
docker compose -f deploy/docker-compose.yml exec -T app sh -c '[ "$(id -u)" = "0" ] && echo ROOT || echo NON_ROOT'

# 镜像体积（jlink 裁剪后 /opt/jre 约 64 MB；docker images 约 394 MB）
docker images --format '{{.Repository}}:{{.Tag}}  {{.Size}}' | grep campus-overflow
docker compose -f deploy/docker-compose.yml exec -T app du -sh /opt/jre

# 镜像内不应出现明文口令
docker compose -f deploy/docker-compose.yml exec -T app sh -c 'env | grep -iE "password|secret" | wc -l'
docker history --no-trunc campus-overflow-backend:local | grep -iE "password|secret"
```

---

## 11. 安全与运维基线

- [x] 后端镜像以 UID/GID 10001 运行，`Dockerfile` 中显式 `USER`，无 root。
- [x] 镜像内不含源码、构建工具与任何密钥；口令全部运行时注入。
- [x] `3306` / `6379` 仅绑定 `127.0.0.1`，不对局域网暴露。
- [x] `.env` 被 `.gitignore` 忽略；CI 使用 Secrets，不落盘。
- [x] Grafana 关闭自助注册（`GF_USERS_ALLOW_SIGN_UP=false`），admin 口令随 `.env` 管理。
- [x] 所有服务统一自定义网络 `campus-overflow-net`，容器间用服务名互访，不使用 `host.docker.internal`。
- [x] 数据卷持久化：`mysql-data`、`redis-data`、`prometheus-data`、`grafana-data`。

变更记录：v1.0（Lab8 首次上线版）—— 建立容器化部署、编排、运维与冒烟流程。
