# biz-user 收藏商品能力

## 前置条件

- 当前用户身份来自登录上下文。
- 入参对象为 `storeGoodsId`，不是抽象 SPU 或商品名称。
- 收藏前用 CodeGraph 追踪 `StoreGoodsApi.selectById` 和 repository 查询。

## 链路与状态

`UserCollectionServiceImpl.collectProduct` -> `UserCollectionRepository.findWithDeletedByUserIdAndProductId` -> `StoreGoodsApi.selectById` -> 保存 `UserCollectionDTO`。

查询先取当前用户有效记录，再由 `StoreGoodsApi.listByIds` 实时富化；取消使用逻辑删除。历史快照不因铺货删除或远程富化失败而清空。

## 红线

- 不得用请求中的他人 userId 覆盖登录身份。
- 不得直接依赖 biz-store infrastructure 或内部 model。
- 新增收藏前必须处理已逻辑删除记录，复活/新建语义须以代码和测试确认。
- “收藏礼包”先拆收藏关系与账户权益，并读取 biz-account 技能。

## 验收

无效铺货、重复收藏、取消后再收藏、铺货删除、富化失败均须有验证；修改后复查 CodeGraph 调用链。
