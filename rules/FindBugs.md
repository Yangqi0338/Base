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
