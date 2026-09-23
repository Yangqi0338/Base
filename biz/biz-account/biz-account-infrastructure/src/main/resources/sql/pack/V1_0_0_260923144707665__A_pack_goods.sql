ALTER TABLE
  `pack_goods` MODIFY COLUMN `type` int NULL COMMENT '类型(角色 ID)[1平台管理员,2平台员工,1000会员,1001供应商,1002渠道商,1003服务商,1004脉脉通渠道商]',
  MODIFY COLUMN `level` int NULL COMMENT '礼包等级',
  MODIFY COLUMN `amount` bigint NULL COMMENT '礼包金额',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '礼包名称',
  MODIFY COLUMN `img` varchar(255) NULL COMMENT '礼包图片',
  MODIFY COLUMN `desc` varchar(255) NULL COMMENT '礼包简介',
  MODIFY COLUMN `state` int NULL COMMENT '状态[1是|启用,0否|禁用]',
  COMMENT = '入会礼包商品(pack_goods)持久化对象';
