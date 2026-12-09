# 端到端测试（模板表 3 的 e2e/）

零依赖 Node 脚本，经真实 HTTP 走一条完整问答链路。

```bash
# 在仓库根目录，先确保 docker compose up -d --build 已启动
node e2e/e2e-smoke.mjs --base http://localhost
# 只读模式（不注册、不发问）
node e2e/e2e-smoke.mjs --base http://localhost --skip-write
# PowerShell 包装
.\e2e\lab6_e2e_frontend.ps1 -Base http://localhost
```

也可以在开发服务器上运行：`node e2e/e2e-smoke.mjs --base http://127.0.0.1:5173`。
