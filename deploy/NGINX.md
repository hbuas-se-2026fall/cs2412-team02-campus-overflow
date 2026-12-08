# 前端网关（成员2 · Lab8）

## 1. 交付物

| 文件 | 作用 |
| --- | --- |
| `deploy/frontend.Dockerfile` | 前端镜像：`node:20-alpine` 构建 → `nginx:1.27-alpine` 运行（多阶段，产物只有 `dist/`） |
| `deploy/nginx.conf.template` | 网关模板：SPA fallback、`/api` 反代、`/actuator/health` 冒烟、`/assets` 缓存、`/healthz` |
| `deploy/.env.example` | 环境变量样例（与团队约定同名） |
| `.dockerignore` | 构建上下文瘦身（排除 `node_modules`、`dist`、`target`、`.git`） |

## 2. 镜像设计

- 构建阶段：`node:20-alpine`，`corepack` 激活 `pnpm@9.15.0`，`pnpm install --frozen-lockfile` + `pnpm build`，产物在 `/src/dist`
- 运行阶段：`nginx:1.27-alpine`，只拷贝 `dist/` 与配置模板
- 内置 `HEALTHCHECK`：`GET /healthz` 返回 200 视为健康
- 构建参数：

| 参数 | 含义 | 默认值 |
| --- | --- | --- |
| `NPM_REGISTRY` | pnpm 安装源 | `https://registry.npmmirror.com` |
| `VITE_USE_MOCK` | `false` 走真实 `/api`；`true` 用前端内置 mock 数据 | `false` |

`VITE_USE_MOCK` 由 Vite 在构建期内联，改它必须重新 `docker build`（compose 里通过 `build.args` 传）。

## 3. 环境变量（与团队约定一致）

| 变量 | 含义 | 示例 |
| --- | --- | --- |
| `BACKEND_URL` | 后端服务访问地址，**含端口的完整基址**，nginx 直接作为上游 | `http://app:8080` |
| `BACKEND_PORT` | 后端容器内部端口，与 `BACKEND_URL` 的端口一致（供 compose 与其他服务引用） | `8080` |
| `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD` / `MYSQL_ROOT_PASSWORD` | 数据库连接（后端使用） | `mysql` / `3306` / `campus_overflow` / `campus` / `campus_dev_pwd` / `root123` |
| `REDIS_HOST` / `REDIS_PORT` | 缓存连接（后端使用） | `redis` / `6379` |

网关只消费 `BACKEND_URL`：模板里的 `${BACKEND_URL}` 在**容器启动时**由官方 entrypoint 的 `envsubst` 渲染（`NGINX_ENVSUBST_FILTER=^BACKEND_URL$` 只放行这一个变量，`$host`、`$remote_addr` 等 nginx 变量不会被误替换），因此**改后端地址不需要重建镜像**。

## 4. 路由规则

| 路径 | 行为 |
| --- | --- |
| `/healthz` | 返回 `ok`，供 Docker / compose 健康检查 |
| `/`（含 `/questions`、`/notifications` 等前端路由） | `try_files $uri $uri/ /index.html`，刷新不 404 |
| `/assets/*` | 命中带哈希产物，`Cache-Control: public, immutable`，缓存 30 天 |
| `/api/*` | 反代 `${BACKEND_URL}`，保留原路径，透传 `Host`/`X-Real-IP`/`X-Forwarded-*`，同源保证 Cookie 与 CSRF 双提交可用 |
| `/actuator/health` | 反代到后端健康检查，供部署冒烟 |
| `/v3/api-docs`、`/swagger-ui` | 反代到后端，便于调试 |

两个关键写法：

```nginx
resolver 127.0.0.11 ipv6=off valid=10s;
set $backend "${BACKEND_URL}";
...
proxy_pass $backend;
```

- 直接写 `proxy_pass ${BACKEND_URL};` 时，渲染后是**字面量**，nginx 会在**启动阶段**解析上游；上游没就绪就直接 `[emerg] host not found in upstream` 退出
- 用 `set $backend` 保留变量后，nginx 改为**请求时**用 `resolver` 解析，上游暂时不在线只返回 502，容器不会崩
- `resolver 127.0.0.11` 是 **user-defined 网络**里的 Docker 内置 DNS；默认 bridge 没有这个地址（compose 默认就是 user-defined，正式部署不受影响）

## 5. compose 对接

`deploy/docker-compose.yml` 中网关段：

```yaml
  nginx:
    build:
      context: ..
      dockerfile: deploy/frontend.Dockerfile
      args:
        VITE_USE_MOCK: ${VITE_USE_MOCK:-false}
    container_name: co-nginx
    environment:
      BACKEND_URL: ${BACKEND_URL:-http://app:8080}
      NGINX_ENVSUBST_FILTER: "^BACKEND_URL$$"
    depends_on:
      app: { condition: service_healthy }
    ports: ["80:80"]
    healthcheck:
      test: ["CMD", "wget", "-qO-", "http://127.0.0.1/healthz"]
```

## 6. 本地验证

### 6.1 构建

```powershell
cd D:\DeepSeekworks\cs2412-team02-campus-overflow
docker build -f deploy/frontend.Dockerfile -t co-web:lab8 .
```

### 6.2 单容器验页面与 SPA（不需要后端）

```powershell
docker network create co-net 2>$null
docker run -d --name co-web --network co-net -p 8080:80 -e BACKEND_URL=http://app:8080 co-web:lab8

curl.exe -s -o NUL -w "root=%{http_code}\n"       http://localhost:8080/
curl.exe -s -o NUL -w "spa=%{http_code}\n"        http://localhost:8080/questions
curl.exe -s -o NUL -w "deep=%{http_code}\n"       http://localhost:8080/questions/1
curl.exe -s -o NUL -w "healthz=%{http_code}\n"    http://localhost:8080/healthz
```

期望全部 200，且 `/questions`、`/questions/1` 返回 `index.html`（fallback 生效）。

### 6.3 整套 compose（推荐，最接近验收形态）

```powershell
Copy-Item deploy/.env.example deploy/.env
docker compose -f deploy/docker-compose.yml up -d --build
docker compose -f deploy/docker-compose.yml ps
```

要点：

- compose 的项目目录是 `deploy/`，所以 `.env` 要放在 **`deploy/.env`**；放在仓库根目录不生效（除非加 `--env-file`）
- 需要演示数据时把 `deploy/.env` 里 `SPRING_PROFILES_ACTIVE` 设为 `dev,demo`，演示账号见 `DemoDataSeeder`（`2023001` / `Campus2026`）
- 宿主机已有本地 MySQL 占着 3306 时，把 `deploy/.env` 的 `MYSQL_HOST_PORT` 改成 `3307`（容器内仍是 3306）
- 端到端验证：

```powershell
curl.exe -s -o NUL -w "page=%{http_code}\n"  http://localhost/
curl.exe -s -o NUL -w "spa=%{http_code}\n"   http://localhost/questions
curl.exe -s -o NUL -w "api=%{http_code}\n"   http://localhost/api/v1/questions
curl.exe -s http://localhost/api/v1/questions
```

期望 `/`、`/questions`、`/api/v1/questions` 均 200，最后一条返回带内容的问题 JSON。

### 6.4 浏览器登录（真实模式）

前端没有登录页，需先在页面 Console 建立会话（demo 账号 `2023001` / `Campus2026`）：

```js
await fetch('/api/v1/auth/csrf', {credentials:'same-origin'});
const xsrf = decodeURIComponent(document.cookie.split('; ').find(c=>c.startsWith('XSRF-TOKEN='))?.split('=')[1] || '');
await fetch('/api/v1/auth/login', {
  method:'POST', credentials:'same-origin',
  headers:{'Content-Type':'application/json','X-XSRF-TOKEN':xsrf},
  body: JSON.stringify({username:'2023001', password:'Campus2026'})
}).then(async r=>console.log(r.status, await r.text()));
```

成功（200）后刷新页面即可看到真实数据。

## 7. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 刷新 `/questions` 出现 404 | `try_files` 未配置或未指向 `/index.html`；本模板已内置 |
| `/api` 返回 502 | ① 容器在默认 bridge 上（`127.0.0.11` 不存在）→ 加 `--network`；② `BACKEND_URL` 写错或后端未 healthy；③ 后端端口与 `BACKEND_URL` 不一致 |
| nginx 启动即退出，日志 `host not found in upstream` | 用了字面量 `proxy_pass ${BACKEND_URL}`；本模板已改为 `set $backend` + resolver |
| compose 起来但 `.env` 不生效 | `.env` 放错位置：应放 `deploy/.env`，或加 `--env-file` |
| `ports are not available: 3306` | 宿主机本地 MySQL 占用 3306 → `deploy/.env` 设 `MYSQL_HOST_PORT=3307` |
| `docker build` 卡在 `pnpm install` | 换源：`--build-arg NPM_REGISTRY=https://registry.npmjs.org` |
| 页面白屏但 200 | `vite.config.ts` 的 `base` 被改动，静态资源路径不匹配 |
