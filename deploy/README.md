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
| `SPRING_PROFILES_ACTIVE` | `dev` | 后端 profile（演示数据用 `dev,demo`） |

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