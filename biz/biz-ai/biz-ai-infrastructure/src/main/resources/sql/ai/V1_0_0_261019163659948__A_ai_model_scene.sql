ALTER TABLE
  `ai_model_scene`
ADD
  COLUMN `output_count_min` int NULL COMMENT '出图数量下限(白底图恒 1 张不适用; 场景图=用户可选张数下限; 主图套图/详情页套图固定 5 张时上下限同填 5; 生视频不适用须为空)' AFTER `output_count_limit`;
