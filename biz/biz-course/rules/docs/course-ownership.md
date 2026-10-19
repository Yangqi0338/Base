# biz-course 课程拥有关系

## 唯一维度

课程权限按 `courseId + accountId + identity` 判断。`accountId` 单独判断不充分。

## 链路

购买入口创建购买记录并协作订单/支付 port；支付成功回调后写入 `CourseAccountRelation`。Repository 的 exists/find/insert 方法必须保留 identity 条件。

## 红线

- 支付未成功不得写拥有关系。
- 支付成功回调必须检查重复回调和唯一约束。
- `courseNo` 是冗余字段，修改策略前先查历史关系和查询链路。
- 账户礼包、订单、财务信息必须走对应公开契约。
