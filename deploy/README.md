# 部署约定（CampusOverflow）

本目录是本地 / 测试环境的一键编排入口。所有人按同一套服务名、端口和环境变量联调，避免“各人一套配置”。

## 1. 服务名与端口

| 服务 | compose service | 容器名 | 端口 | 说明 |
|---|---|---|---|---|
| 后端 | `app` | `co-app` | `8080` | Spring Boot，`SERVER_PORT=8080` |
| 前端网关 | `nginx` | `co-nginx` | `80` | 静态资源 + `/api` 反代到 `http://app:8080` |
| MySQL | `mysql` | `co-mysql` | `3306` | 库名/账号由 `DB_*` 控制 |
| Redis | `redis` | `co-redis` | `6379` | 会话、缓存、排行榜 |
| Prometheus | `prometheus` | `co-prometheus` | `9090` | `--profile observability` |
| Grafana | `grafana` | `co-grafana` | `3000` | `--profile observability` |

## 2. 环境变量（唯一一套命名）

复制 `deploy/.env.example` 为 `deploy/.env` 后按需修改：

| 变量 | 默认值 | 使用方 |
|---|---|---|
| `DB_HOST` | `mysql` | 后端 `spring.datasource.url` |
| `DB_PORT` | `3306` | 后端 |
| `DB_NAME` | `campus_overflow` | 后端 + MySQL 初始化 |
| `DB_USER` | `campus` | 后端 + MySQL 初始化 |
| `DB_PASSWORD` | `campus_dev_pwd` | 后端 + MySQL 初始化 |
| `REDIS_HOST` | `redis` | 后端 session/cache/leaderboard |
| `REDIS_PORT` | `6379` | 后端 |
| `BACKEND_URL` | `http://app:8080` | nginx 反代；Vite 开发代理 |
| `SERVER_PORT` | `8080` | 后端监听端口 |
| `SPRING_PROFILES_ACTIVE` | `dev,demo` | 后端 profile；默认导入演示数据（20 个问题、6 个账号），生产部署改为 `prod` |
| `BACKEND_IMAGE` / `WEB_IMAGE` | 本地 build 的 `campus-overflow-app:local` / `campus-overflow-nginx:local` | CI 远程部署时注入 GHCR 镜像；`docker compose pull` 使用 |

宿主机直接跑后端/前端时，把 `DB_HOST`、`REDIS_HOST` 改成 `127.0.0.1`，`BACKEND_URL` 改成 `http://localhost:8080`。

## 3. 常用命令

```bash
# 起完整环境
docker compose -f deploy/docker-compose.yml up -d --build

# 只起中间件
docker compose -f deploy/docker-compose.yml up -d mysql redis

# 查看状态 / 日志
docker compose -f deploy/docker-compose.yml ps
docker compose -f deploy/docker-compose.yml logs -f app nginx

# 停止（保留数据卷）
docker compose -f deploy/docker-compose.yml down

# 停止并清空数据库（重新验证 Flyway）
docker compose -f deploy/docker-compose.yml down -v
```

访问：

- 前端：<http://localhost>
- 后端：<http://localhost:8080>
- 健康检查：<http://localhost/actuator/health>、<http://localhost:8080/actuator/health>
- Swagger：<http://localhost:8080/swagger-ui.html>

## 4. nginx 模板

`deploy/nginx.conf.template` 中的 `${BACKEND_URL}` 由官方 nginx 镜像启动时的 envsubst 渲染。
compose 设置了 `NGINX_ENVSUBST_FILTER=^BACKEND_URL$`，因此只替换 `BACKEND_URL`，不会误替换
nginx 自身的 `$host`、`$remote_addr`、`$uri` 等变量。

渲染结果可在容器内确认：

```bash
docker exec co-nginx cat /etc/nginx/conf.d/default.conf
docker exec co-nginx nginx -t
```

## 5. 监控与告警（observability profile）

```bash
docker compose -f deploy/docker-compose.yml --profile observability up -d
```

| 组件 | 地址 | 账号 |
|---|---|---|
| Prometheus | <http://localhost:9090> | 无 |
| Grafana | <http://localhost:3000> | `admin` / `admin`（首次登录改密） |

- Prometheus 抓取 `app:8080/actuator/prometheus`，目标状态在 <http://localhost:9090/targets> 查看。
- 告警规则：`deploy/alert-rules.yml`（发件箱积压、死信、5xx 比例、P95 延迟）。
- Grafana 自动配置 Prometheus 数据源与 Dashboard **CampusOverflow 运行监控**（uid `campus-overflow`）。
- 配置目录：`deploy/grafana/provisioning/`，面板：`deploy/grafana/dashboards/campus-overflow.json`。

## 6. 部署后冒烟测试

```powershell
.\deploy\smoke-test.ps1 -BaseUrl http://localhost
```

```bash
BASE_URL=http://localhost sh deploy/smoke-test.sh
```

检查 `/actuator/health`、`/api/v1/auth/csrf`、SPA 首页三项，任一失败返回非 0。
详细运维流程见 [`docs/lab8/运维手册.md`](../docs/lab8/运维手册.md)。