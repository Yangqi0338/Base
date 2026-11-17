ALTER TABLE
  `spu`
ADD
  COLUMN `first_list_time` datetime NULL COMMENT '首次上架时间(仅首次进入在售状态时写入, 下架重上、修改商品或重新审核不重置)' AFTER `audit_pass_time`,
  MODIFY COLUMN `sale_attribute` json NULL COMMENT '销售属性(JSON 列, 对象直传, 格式 [{"name":"颜色","value":"[\"黑色\",\"白色\"]"}]; value 字段存原样字符串, getSpuAttributeDiff 依赖 JSON.parseArray 解析)';
