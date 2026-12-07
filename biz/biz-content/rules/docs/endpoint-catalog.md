# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| 待补 | 先查询 | 待补 | 待补 | 待补 | 待补 | 待补 |
| HTTP POST | MaterialController.detail | /material/detail | MaterialNoReq | SUPPLIER，当前登录 accountId | MaterialServiceImpl.detail → MaterialDomain.detail → MaterialRepository.findByNo | 2026-10-22 |
| HTTP POST | MaterialController.edit | /material/edit | MaterialEditReq | SUPPLIER，当前登录 accountId | MaterialServiceImpl.edit → MaterialDomain.edit → MaterialFileApi.verify / MaterialRepository.updateContent | 2026-10-22 |
| RPC | MaterialRelationFacade.prepareSpuVideo | prepareSpuVideo | MaterialSpuVideoBindRpcCommand | 调用方传入当前 accountId，内容域校验源素材归属 | MaterialRelationFacadeImpl → MaterialDomain.prepareSpuVideo → MaterialRepository / MaterialFileApi | 2026-11-12 源码核对；Base CodeGraph 未初始化 |
| RPC | MaterialFacade.spuVideoCounts | spuVideoCounts | MaterialSpuIdsRpcQuery | 按 SPU 主键列表统计 | MaterialFacadeImpl → MaterialDomain.spuVideoCounts → MaterialRelationRepository；按 SPU 分组并对素材 ID 去重 | 2026-12-07 MaterialSpuVideoCountTest |
| RPC | MaterialRelationFacade.appendSpuVideoRelations | appendSpuVideoRelations | MaterialSpuVideoRelationsRpcCommand | 内容域校验素材与 SPU 账号归属 | MaterialRelationFacadeImpl → MaterialDomain.appendSpuVideoRelations → MaterialRelationDomain → MaterialRelationRepository | 2026-11-12 源码核对；Base CodeGraph 未初始化 |
| MQ 生产 | MessageApiImpl | tag=material:create | MaterialCreatedEvent(materialId/supplierId/occurredAt) | 无 | bizType 非空素材真实插入后由 MaterialDomainImpl 发布 | 2026-11-23 sync / impact MaterialDomainImpl |
| MQ 生产 | MessageApiImpl | tag=material:relation:create | MaterialRelationCreatedEvent(supplierId/occurredAt/relations[materialId/bizId]) | 无 | 上传、追加或项目关系真实写入后发布，一次动作一条 | 2026-11-23 sync / impact MaterialDomainImpl |
| MQ 生产 | MessageApiImpl | tag=video:reference:create | VideoReferenceCreatedEvent(videoId/materialId/supplierId/occurredAt) | 无 | 渠道正常 video 保存成功后发布 | 2026-11-23 sync / impact MaterialDomainImpl |
| HTTP 迁移 | VideoController.getRecommendList | 原 POST /admin/video/getRecommendList 已移除 | 无 | 新入口由 plugin-wxapp 提供 | POST /wxapi/admin/video/getRecommendList → VideoDomain | 2026-11-27 VideoControllerRouteTest |

能力卡片、编辑缺省规则与关键测试见 [material 契约](D:/project/zhai/rebuild/docs/planning/104-material-detail-edit/material-contract.md)。详情与编辑仅处理账号下素材，不自动改变商品关联。

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
