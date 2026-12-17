# FindBugs — 全局待复现问题台账

## 状态

- 待复现：尚未稳定复现，需补充最小场景或运行日志
- 待解决：已确认问题，尚未完成修复
- 已完成：已修复并完成验证

## 问题记录

### FB-001：内部类入参的 QDox Javadoc 动态解析失败

- 状态：待复现
- 现象：GlobalExceptionHandler 动态处理校验异常时，部分内部类入参无法读取字段 Javadoc，错误信息缺少字段主体
- 初步线索：运行时类名可能包含 `$`，CommonUtil.loadJavaSource 按内部类名查找 `Outer$Inner.java`，实际源码文件为 `Outer.java`
- 影响范围：MethodArgumentNotValidException、BindException、ConstraintViolationException 的字段文案拼接
- 待补证据：真实请求类、异常类型、targetClass、fieldName、QDox 解析失败日志
- 处理原则：复现前不修改 CommonUtil 内部类源码定位逻辑

### FB-002：StoreGoodsDomainImplDistributionVideoTest.updateAggPropagatesOfflineVideoFailure 存量失败

- 状态：待解决
- 现象：updateAgg 视频下架失败传播用例断言 doThrow 的 BusinessException("视频不存在") 原样抛出, 实际在更早环节被 ThrowsException.isTrue 以 "商品供应商记录不存在" 拦截 (2026-12-15 stash 验证为存量失败, 与证书/选品改动无关)
- 影响范围：biz-store-domain 单测 1 例; 业务运行时行为待确认 (疑 updateAgg 前置校验链新增供应商存在性检查后测试夹具未同步)
- 待补证据：updateAgg 调用链中该 ThrowsException 的确切行号与触发条件
### FB-003：biz-ai-domain 三个测试类 AiImageDrawRequest 构造器签名过期

- 状态：待解决
- 现象：`AiImageDesignDomainTest` / `AiImageDomainBatchTest` / `ImageDesignSceneStrategyTest` 按旧参数个数调 AiImageDrawRequest 构造器, testCompile "找不到合适的构造器" (2026-12-15 stash 验证为存量失败, 与证书/订单节点改动无关)
- 影响范围：biz-ai-domain 单测编译; 主代码不受影响
- 待补证据：AiImageDrawRequest 字段演进历史 (疑加字段后测试夹具未同步)
