CREATE TABLE `cci_income_pool` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `total_capital` decimal(24, 8) NOT NULL COMMENT '总资金 S(高精度小数, 初始 0)',
  `virtual_capital` decimal(24, 8) NOT NULL COMMENT '虚拟资金 V(高精度小数, 初始 0)',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) COMMENT = 'CCI 资金池持久化对象

<p>全局单行: 总资金与虚拟资金随换算原子回写, 高精度小数避免价格漂移</p>';
