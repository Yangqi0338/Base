# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| 待补 | 先查询 | 待补 | 待补 | 待补 | 待补 | 待补 |
| HTTP POST | MaterialController.detail | /material/detail | MaterialNoReq | SUPPLIER，当前登录 accountId | MaterialServiceImpl.detail → MaterialDomain.detail → MaterialRepository.findByNo | 2026-10-22 |
| HTTP POST | MaterialController.edit | /material/edit | MaterialEditReq | SUPPLIER，当前登录 accountId | MaterialServiceImpl.edit → MaterialDomain.edit → MaterialFileApi.verify / MaterialRepository.updateContent | 2026-10-22 |

能力卡片、编辑缺省规则与关键测试见 [material 契约](D:/project/zhai/rebuild/docs/planning/104-material-detail-edit/material-contract.md)。详情与编辑仅处理账号下素材，不自动改变商品关联。

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
