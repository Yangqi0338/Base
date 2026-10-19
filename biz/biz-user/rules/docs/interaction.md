# biz-user 互动能力

CodeGraph 已确认入口包括 `UserInteractionController`、`UserInteractionDomain`、`InteractionProvider`。新增互动类型前必须查询 `InteractionAddReq`、互动枚举、repository 唯一约束和调用方。

在代码和测试未证实前，不得自行声明互动可重复、幂等、计数或取消语义。
