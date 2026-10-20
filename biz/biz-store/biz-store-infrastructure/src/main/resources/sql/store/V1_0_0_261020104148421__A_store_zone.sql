ALTER TABLE
  `store_zone` MODIFY COLUMN `zone_code` varchar(255) NULL COMMENT '专区code（仅专区头行有值）',
  MODIFY COLUMN `state` int NULL COMMENT '状态: 启用 / 禁用, 落库 0/1, 见 {@link CommonEnum.YesOrNo}[1是|启用,0否|禁用]',
ADD
  COLUMN `goods_num` int NULL COMMENT '商品个数' AFTER `state`,
ADD
  COLUMN `order_num` int NULL COMMENT '订单个数' AFTER `goods_num`,
ADD
  COLUMN `background_images` varchar(2000) NULL COMMENT '背景图（逗号拼接）' AFTER `order_num`,
ADD
  COLUMN `data_type` int NULL COMMENT '数据类型：0 专区本地数据,1 商品快照[0专区本地数据,1专区商品快照]' AFTER `background_images`,
ADD
  COLUMN `pid` bigint NULL COMMENT '上级专区id（专区行为 0，商品快照行为专区头 id）' AFTER `data_type`,
ADD
  COLUMN `goods_id` bigint NULL COMMENT '商品id（商品快照行）' AFTER `pid`,
ADD
  COLUMN `store_id` bigint NULL COMMENT '门店id（商品快照行）' AFTER `goods_id`,
ADD
  COLUMN `store_name` varchar(255) NULL COMMENT '门店名称（商品快照行）' AFTER `store_id`,
ADD
  COLUMN `goods_info` json NULL COMMENT '商品信息快照（JSON 列，预留）' AFTER `store_name`,
ADD
  INDEX `auto_idx_store_zone_data_type`(`data_type`) COMMENT '数据类型：0 专区本地数据,1 商品快照',
ADD
  INDEX `auto_idx_store_zone_pid`(`pid`) COMMENT '上级专区id（专区行为 0，商品快照行为专区头 id）',
ADD
  INDEX `auto_idx_store_zone_goods_id`(`goods_id`) COMMENT '商品id（商品快照行）',
ADD
  INDEX `auto_idx_store_zone_store_id`(`store_id`) COMMENT '门店id（商品快照行）',
  COMMENT = '门店专区领域对象

<p>单表两型：{@code dataType=LOCAL} 为专区头，{@code dataType=GOODS} 为专区商品快照行，
快照行通过 {@code pid} 关联专区头主键。</p>';
