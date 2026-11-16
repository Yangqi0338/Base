# biz-store 问题清单

已解决或正在解决的问题登记于此。每项须包含状态、证据、影响范围、负责人和验证命令；关闭问题须保留结论。

### FB-STORE-001：批量修改商品吞掉视频下架异常导致 rollback-only

- 状态：已完成
- 证据：`StoreGoodsController.batchUpdateDistributions` 提交事务时抛 `UnexpectedRollbackException`；源码确认 `updateAgg` 捕获参与当前事务的 `offlineGoodsVideo` 异常后继续执行，RED 用例 `updateAggPropagatesOfflineVideoFailure` 修复前因异常未抛出而失败
- 影响范围：`updateAgg` 的旧营销视频换绑；内容域下架操作同步改为幂等，失效视频引用不再触发该异常
- 负责人：Kimi
- 修复结论：不再吞掉事务内视频下架异常，保留真实异常传播；由内容域幂等下架处理已不存在的视频
- 验证命令：`mvn -pl biz/biz-store/biz-store-domain,biz/biz-content/biz-content-domain -am -Dmaven.build.cache.enabled=false test -q`
