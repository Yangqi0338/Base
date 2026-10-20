CREATE TABLE `material_relation` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `material_id` bigint NULL COMMENT '素材主键(外置素材业务为空)',
  `biz_id` bigint NOT NULL COMMENT '业务主键 (SPU 主键 / 项目主键)',
  `type` tinyint NOT NULL COMMENT '业务类型(1 商品短视频, 2 项目视频)[1商品短视频,2项目视频]',
  `name` varchar(255) NULL COMMENT '业务展示名(项目视频名称; 商品短视频可空, 回显取素材名)',
  `url` varchar(512) NULL COMMENT '外部素材地址(项目视频等外置素材必填; 素材库短视频可空)',
  `sort` int NULL COMMENT '顺序(从 0 开始, 同业务下升序)',
  `extra` varchar(1024) NULL COMMENT '业务扩展信息',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_type_biz_id`(`type`, `biz_id`, `del_flag`, `sort`),
  INDEX `auto_idx_type_material_id`(`type`, `material_id`, `del_flag`),
  UNIQUE INDEX `auto_idx_type_biz_material`(`type`, `biz_id`, `material_id`, `del_flag`)
) COMMENT = '素材关联数据对象

<p>统一承载「业务对象 ↔ 素材」的多对多关系: 商品短视频引用素材库主键,
项目视频等外置素材业务保存地址快照</p>';
