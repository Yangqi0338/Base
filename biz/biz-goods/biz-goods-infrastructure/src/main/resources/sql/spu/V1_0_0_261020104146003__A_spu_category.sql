ALTER TABLE
  `spu_category` MODIFY COLUMN `brand_id_list` varchar(255) NULL COMMENT '已绑定的品牌 ID 集合, 逗号分隔无尾逗号 (如 "11,12,13")

<p>整存整取, 无 like 查询, 故不加尾逗号, 与 industry.category_id_list 同格式 ({@code BizUtil#addIdString})</p>';
