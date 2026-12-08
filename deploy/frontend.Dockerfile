# 与仓库的 pnpm-lock.yaml 保持一致：corepack 激活 pnpm，frozen-lockfile 保证可复现
FROM node:20-alpine AS build

WORKDIR /src

ARG NPM_REGISTRY=https://registry.npmmirror.com
ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0
ENV COREPACK_NPM_REGISTRY=${NPM_REGISTRY}

RUN corepack enable && corepack prepare pnpm@9.15.0 --activate

COPY frontend/package.json frontend/pnpm-lock.yaml frontend/.npmrc ./
# prepare 脚本（node scripts/setup-husky.mjs）在 pnpm install 时执行，需先复制
COPY frontend/scripts/ ./scripts/
RUN pnpm install --frozen-lockfile --registry=${NPM_REGISTRY}

COPY frontend/ ./

ARG VITE_USE_MOCK=false
ENV VITE_USE_MOCK=${VITE_USE_MOCK}

RUN pnpm build

FROM nginx:1.27-alpine

# 模板由容器 entrypoint 的 envsubst 渲染，BACKEND_URL 由 compose 注入
COPY deploy/nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /src/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1/healthz || exit 1
