# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| HTTP POST | SpuController.spuCount | /goods/spu/spuCount | 无业务入参，旧查询 body 忽略 | SUPPLIER，当前登录 accountId | SpuDomain.spuStateCounts → SpuRepository.stateCountMap；五状态补零 | 2026-12-07 SpuControllerStateCountTest |
| HTTP POST | SpuController.videoBind | /goods/spu/video/bind | SpuVideoBindCommand | SUPPLIER，当前登录 accountId | SpuDomain.appendSpuVideos → MaterialVideoApi / SpuRepository / MaterialFacade.appendSpuVideoRelations | 2026-12-07 SpuControllerVideoBindTest |
| 待补 | 先查询 | 待补 | 待补 | 待补 | 待补 | 待补 |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。

## SPU 标签展示

已实现能力、已核实入口和验证边界见 [SPU 标签能力卡片](spu-display-tags.md)
