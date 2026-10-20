ALTER TABLE
  `material` MODIFY COLUMN `media_type` tinyint NOT NULL COMMENT '媒体类型

<p>图片/视频二分; 落库 TINYINT 码值由 {@link MaterialMediaType} 的 {@code @EnumValue} 映射, 列值不变</p>[0图片,1视频]',
  MODIFY COLUMN `source` tinyint NOT NULL COMMENT '素材来源

<p>区分素材进入素材库的业务入口; 落库 TINYINT 码值由 {@link MaterialSource} 的 {@code @EnumValue} 映射, 列值不变</p>[0本地上传,1AI生成,2商品短视频]',
  COMMENT = '素材数据实体

<p>供应商私有图片与视频仓库, 按账号隔离; 图片视频共用一张表, 以媒体类型区分</p>';
