CREATE TABLE `material` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `material_no` varchar(64) NOT NULL COMMENT '素材业务号',
  `account_id` bigint NOT NULL COMMENT '账号 ID(素材隔离键, 一切读写条件都带此字段)',
  `media_type` tinyint NOT NULL COMMENT '媒体类型(取 MaterialMediaType 码值: 0 图片, 1 视频)',
  `source` tinyint NOT NULL COMMENT '素材来源(取 MaterialSource 码值: 0 本地上传, 1 AI 生成)',
  `name` varchar(255) NULL COMMENT '素材展示名(同账号重名时后端自动追加后缀)',
  `url` varchar(512) NOT NULL COMMENT '素材地址(平台存储的公网地址, 与账号组成唯一索引防重复登记)',
  `format` varchar(16) NULL COMMENT '文件格式',
  `size_bytes` bigint NULL COMMENT '文件大小(字节)(以服务端回读结果为准)',
  `width` int NULL COMMENT '宽(像素)',
  `height` int NULL COMMENT '高(像素)',
  `duration_ms` int NULL COMMENT '视频时长(毫秒)(图片为空)',
  `cover_url` varchar(512) NULL COMMENT '视频封面地址(图片为空)',
  `source_biz_no` varchar(64) NULL COMMENT '来源业务号(AI 来源时存生成任务号, 本地上传为空)',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_account_type_id`(`account_id`, `media_type`, `del_flag`, `id`),
  UNIQUE INDEX `auto_idx_account_url`(`account_id`, `url`, `del_flag`),
  UNIQUE INDEX `auto_idx_material_no`(`material_no`)
) COMMENT = '素材数据实体

<p>供应商私有图片与视频仓库, 按账号隔离; 图片视频共用一张表, 以媒体类型区分</p>';
