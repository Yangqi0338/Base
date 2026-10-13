ALTER TABLE
  `ai_model_scene` MODIFY COLUMN `input_image_count` int NULL COMMENT '输入商品图数量上限(白底图恒为1; 场景图上限4; 商品套图上限5; 生视频上限4; 对应绘蛙 itemImages 上传数量)',
  MODIFY COLUMN `input_image_size_max_kb` int NULL COMMENT '单张输入图大小上限(单位 KB; 生图三场景与生视频统一单图 20KB~15360KB, 且分辨率大于 400*400, 此处仅存上限)',
  MODIFY COLUMN `input_image_size_min_kb` int NULL COMMENT '单张输入图大小下限(单位 KB; 生图三场景与生视频统一不小于 20KB)',
  MODIFY COLUMN `input_image_width_min` int NULL COMMENT '输入图宽度下限(单位像素; 生图三场景与生视频统一大于 400)',
  MODIFY COLUMN `input_image_height_min` int NULL COMMENT '输入图高度下限(单位像素; 生图三场景与生视频统一大于 400)',
  MODIFY COLUMN `supported_formats` json NULL COMMENT '支持的输入图格式(JSON 数组字符串; 生图三场景与生视频统一 jpg/jpeg/png)',
  MODIFY COLUMN `description_limit` int NULL COMMENT '文本内容字符数上限(白底图=背景提示词上限500; 场景图=itemDescription 上限1000; 商品套图=productFeatures 上限2500; 生视频=itemDescription 上限3000)',
  MODIFY COLUMN `ratios` json NULL COMMENT '支持的出图比例(JSON 数组字符串; 生图场景图与商品套图支持 1:1/3:4/4:3/9:16/16:9; 生视频支持 16:9/9:16/1:1; 白底图不支持; 列表首项即默认比例)',
  MODIFY COLUMN `resolutions` json NULL COMMENT '支持的出图分辨率(JSON 数组字符串; 生图仅场景图支持 4K/2K/1K; 生视频支持 720/1080; 白底图与商品套图不支持; 列表首项即默认分辨率)',
  MODIFY COLUMN `output_count_limit` int NULL COMMENT '单次出图数量上限(场景图上限4; 白底图上限8; 商品套图对应 detailPageImageTypeConfigs[].outputSize 上限8; 生视频不适用)',
  MODIFY COLUMN `min_duration` int NULL COMMENT '最短时长(单位秒, 生视频场景使用, 取值 10~15)',
  MODIFY COLUMN `max_duration` int NULL COMMENT '最长时长(单位秒, 生视频场景使用, 取值 10~15)',
  MODIFY COLUMN `ext` json NULL COMMENT '场景专有扩展配置(JSON 对象字符串; 白底图 {"supportedCategories":[2000,3000]} 取 AiImageClassify 枚举编码, 空表示不限; 商品套图 {"supportedTaskQualities":[2,1],"imageTypes":[{"type":5,"outputSizeMax":8}]}; 场景图与生视频留空)',
  COMMENT = 'AI 模型场景能力配置

<p>一个模型按业务场景各存一条能力参数, 供平台配置与任务发起时按场景取用</p>';
