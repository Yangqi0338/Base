# biz-content 问题清单

已解决或正在解决的问题登记于此。每项须包含状态、证据、影响范围、负责人和验证命令；关闭问题须保留结论。

### FB-CONTENT-001：商品视频已不存在时下架仍抛异常

- 状态：已完成
- 证据：RED 用例 `VideoDomainTest.offlineGoodsVideoIgnoresMissingVideo` 修复前在 `VideoDomain.offlineGoodsVideo` 抛 `BusinessException`；该异常被店铺批量更新捕获后会把当前事务留为 rollback-only
- 影响范围：商品营销视频下架及调用它的店铺商品换绑、上下架联动
- 负责人：Kimi
- 修复结论：视频已不存在时直接返回，不执行删除；其他异常保持传播
- 验证命令：`mvn -pl biz/biz-store/biz-store-domain,biz/biz-content/biz-content-domain -am -Dmaven.build.cache.enabled=false test -q`
