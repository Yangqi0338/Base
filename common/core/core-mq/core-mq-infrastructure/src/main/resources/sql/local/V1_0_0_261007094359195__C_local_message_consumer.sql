CREATE TABLE `local_message_consumer` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `local_message_id` bigint NOT NULL COMMENT '本地消息标识',
  `consumer_group` varchar(255) NOT NULL COMMENT '消费组标识',
  `consume_state` int NOT NULL COMMENT '消费状态[0待消费,4消费处理中,1消费成功,2消费失败,3异常:需人工处理]',
  `consume_time` datetime NULL COMMENT '最近消费时间',
  `consume_error_msg` text NULL COMMENT '最近消费错误',
  `consume_error_count` int NOT NULL COMMENT '消费错误次数',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) COMMENT = '本地消息消费组处理记录实体';
