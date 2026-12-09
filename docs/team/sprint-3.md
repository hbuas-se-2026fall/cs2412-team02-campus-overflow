# Sprint3 回顾会议记录（Start‑Stop‑Continue）

- 日期：2026-12-07（Sprint3 第 13 周收尾）
- 参与人员：A、B、C、D、E
- Sprint 目标：完成 Discovery 搜索与通知模块，清理行走骨架，把质量门禁从「指定模块」扩到「全模块」

## 本 Sprint 实际完成

| 事项 | 结果 |
| --- | --- |
| Discovery 搜索、相似问题、标签 | 已合并（PR #31–#33） |
| 通知模块（含发件箱投递） | 已合并（PR #34–#36） |
| 全模块单元测试 + 覆盖率门禁 0.70 | 已生效，`mvn verify` 成为 PR 必过项 |
| SonarQube 质量门禁接入 | 已接入（`vars.SONAR_HOST_URL` 配置后启用） |
| 前端登录闭环 | Sprint3 末追加修复（PR #44） |

## Start（接下来团队要开始做）

1. 开发者在提交 PR 之前，本地先执行 `mvn verify` 与 `pnpm typecheck && pnpm build`，减少 CI 反复报错。
2. 新增业务代码同步编写单元测试，优先保障领域层测试覆盖率。
3. 架构、流程发生重大改动时，同步新增 ADR 文档记录决策（Sprint3 新增 ADR-009）。

## Stop（团队停止做）

1. 不再使用旧的渐进式 CI 门禁，不再只执行部分模块的测试。
2. 不再提交缺少单元测试的业务 PR。
3. 不再忽略 CI 红灯直接合并代码。

## Continue（团队继续保持）

1. 使用独立 feature 分支开发，严格执行 PR 评审流程。
2. 遇到问题及时在群内同步，主动说明依赖阻塞。
3. 文档与代码同 PR 提交，避免事后补文档时遗漏。

## 决议

1. **集成测试转为硬门禁**：Sprint3 期间 `ci.yml` 的集成测试步骤带 `continue-on-error: true`，属于过渡措施；
   Sprint4 起取消该设置，集成测试失败即流水线失败。决策同步写入 [ADR-009](../design/adr/009-渐进式质量门禁.md)。
2. **前端包管理器统一为 pnpm**：仓库锁定 `frontend/pnpm-lock.yaml`，CI 与文档中的 `npm install` 全部改为
   `pnpm install --frozen-lockfile`，不再生成 `package-lock.json`。
3. **复盘记录补日期**：此前 Retro 记录缺日期、Start/Stop 条目自相矛盾，本版一并修正。

## 行动清单

| 负责人 | 行动项 | 状态 |
| --- | --- | --- |
| E | 持续监控 CI 流水线，维护看板，跟进 PR 评审 | 进行中 |
| E | CI 门禁与包管理器修正（本 Sprint 决议 1、2） | 已完成 |
| A | 前端本地默认关闭 mock，验收走真实后端 | 待办 |
| B | ESLint / Husky 与 lint 脚本并入主干 | 待办 |
| C | 登出调用后端、401 清理登录态 | 待办 |
| D | 详情页交互与排行榜页面补齐 | 待办 |
