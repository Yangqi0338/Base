CREATE TABLE `ai_model_scene` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `model_id` bigint NOT NULL COMMENT '所属模型 ID',
  `scene_code` varchar(32) NOT NULL COMMENT '场景编码(取 AiModelSceneCode 枚举名)',
  `scene_name` varchar(64) NOT NULL COMMENT '场景名称',
  `enabled` tinyint NOT NULL COMMENT '是否启用(1 启用, 0 停用)',
  `input_image_count` int NULL COMMENT '输入图数量上限',
  `input_image_size_mb` int NULL COMMENT '单张输入图大小上限(单位 MB)',
  `supported_formats` json NULL COMMENT '支持的输入图格式(JSON 数组字符串)',
  `description_limit` int NULL COMMENT '商品描述字符数上限',
  `ratios` json NULL COMMENT '支持的出图比例(JSON 数组字符串)',
  `resolutions` json NULL COMMENT '支持的出图分辨率(JSON 数组字符串)',
  `output_count_limit` int NULL COMMENT '单次出图数量上限',
  `min_duration` int NULL COMMENT '最短时长(单位秒, 生视频场景使用)',
  `max_duration` int NULL COMMENT '最长时长(单位秒, 生视频场景使用)',
  `ext` json NULL COMMENT '扩展配置(JSON 对象字符串, 承载场景特有的补充参数)',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_model_enabled`(`model_id`, `enabled`, `del_flag`),
  UNIQUE INDEX `auto_idx_model_scene`(`model_id`, `scene_code`, `del_flag`)
) COMMENT = 'AI 模型场景能力配置

<p>一个模型按业务场景各存一条能力参数, 供平台配置与任务发起时按场景取用</p>';
