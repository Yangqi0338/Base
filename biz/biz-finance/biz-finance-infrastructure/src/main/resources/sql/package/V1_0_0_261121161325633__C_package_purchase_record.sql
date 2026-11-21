CREATE TABLE `package_purchase_record` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `package_id` bigint NULL COMMENT '套餐ID',
  `package_name` varchar(255) NULL COMMENT '套餐名称快照',
  `package_type` bigint NULL COMMENT '套餐类型[1席位,2算力,3上链次数,4服务]',
  `account_id` bigint NULL COMMENT '购买人ID',
  `account_type` bigint NULL COMMENT '购买人客户类型[0会员,1供应商,2渠道商,3脉脉通渠道商]',
  `nickname` varchar(255) NULL COMMENT '购买人昵称快照',
  `purchase_price` bigint NULL COMMENT '购买价格',
  `purchase_no` varchar(255) NULL COMMENT '购买单号',
  `state` bigint NULL COMMENT '记录状态[0待支付,1支付成功,2支付失败,3已关闭]',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_account_state_package`(`account_id`, `account_type`, `state`, `package_id`),
  INDEX `auto_idx_package_type`(`package_type`)
) COMMENT = '套餐购买记录(package_purchase_record)持久化对象

<p>一笔套餐购买只保留一行, 记录状态在待支付、购买成功与已关闭之间流转</p>';
