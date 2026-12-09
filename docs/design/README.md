# 设计文档（模板表 3 的 docs/design/）

本目录集中存放架构与设计材料，对应答辩模板 D5/D2 的“系统设计”章节。

| 目录 | 内容 |
|---|---|
| `ddd/` | 事件风暴与领域建模：上下文映射图、聚合分析、术语表、实验三纪要 |
| `adr/` | 架构决策记录 ADR-001～ADR-010，以及 PO 评审意见与事件风暴笔记 |

## 常用入口

- 上下文映射图：[`ddd/ContextMap.png`](ddd/ContextMap.png)
- 聚合分析图：[`ddd/aggregate-analysis.png`](ddd/aggregate-analysis.png)
- 术语表：[`ddd/glossary-v1.0.md`](ddd/glossary-v1.0.md)
- ADR 索引：[`adr/README.md`](adr/README.md)
- 接口文档：启动后访问 <http://localhost:8080/swagger-ui.html>，OpenAPI JSON 在 `/v3/api-docs`

> 目录调整说明：原 `docs/ddd/` 与 `docs/adr/` 已整体迁入本目录，文件内容未改；引用路径统一为
> `docs/design/ddd/...` 与 `docs/design/adr/...`。
