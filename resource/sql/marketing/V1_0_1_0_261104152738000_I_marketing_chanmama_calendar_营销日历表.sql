-- 营销日历主表: 主体字段 + 单日热点/趋势 JSON 列
CREATE TABLE IF NOT EXISTS `marketing_chanmama_calendar`
(
    `id`            BIGINT       NOT NULL COMMENT '主键',
    `day`           DATE         NOT NULL COMMENT '节点开始日期',
    `end_day`       DATE         NOT NULL COMMENT '节点结束日期',
    `festival_type` TINYINT      NOT NULL COMMENT '节点类型: 1 节日, 2 节气, 3 活动, 4 营销节点',
    `range_text`    VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '日期范围文案',
    `surge`         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否展示飙升标签: 0 否, 1 是',
    `title`         VARCHAR(200) NOT NULL COMMENT '节点标题',
    `day_detail`    JSON         NULL COMMENT '单日热点详情 JSON',
    `day_trend`     JSON         NULL COMMENT '单日热度趋势 JSON',
    `last_year_trends` JSON      NULL COMMENT '去年同期热度趋势 JSON',
    `creator_id`    BIGINT       NULL COMMENT '创建人 ID',
    `executor`      JSON         NULL COMMENT '操作人信息 JSON',
    `create_time`   DATETIME     NULL COMMENT '创建时间',
    `update_time`   DATETIME     NULL COMMENT '更新时间',
    `del_flag`      TINYINT      NULL DEFAULT 0 COMMENT '逻辑删除: 0 正常, NULL 已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_day_festival_title` (`day`, `festival_type`, `title`, `del_flag`),
    KEY `idx_day_festival` (`day`, `festival_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='蝉妈妈营销日历';
