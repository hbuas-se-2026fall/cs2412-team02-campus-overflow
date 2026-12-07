# 与仓库的 pnpm-lock.yaml 保持一致：corepack 激活 pnpm，frozen-lockfile 保证可复现
FROM node:20-alpine AS build
WORKDIR /src
RUN corepack enable
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/.npmrc ./
RUN pnpm install --frozen-lockfile
COPY frontend/ ./
RUN pnpm build

FROM nginx:1.27-alpine
# 模板由容器 entrypoint 的 envsubst 渲染，BACKEND_URL 由 compose 注入
COPY deploy/nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /src/dist /usr/share/nginx/html
EXPOSE 80