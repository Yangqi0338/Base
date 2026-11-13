-- 为 store_goods 表添加营销视频ID字段
ALTER TABLE `store_goods`
    ADD COLUMN `video_id` BIGINT(20) NULL COMMENT '营销视频ID' AFTER `up_time`;
