ALTER TABLE
  `app_version` MODIFY COLUMN `app_code` varchar(255) NULL COMMENT '应用编码',
  MODIFY COLUMN `app_name` varchar(255) NULL COMMENT 'app 名称',
  MODIFY COLUMN `app_version` varchar(255) NULL COMMENT 'app 版本',
  MODIFY COLUMN `update_config` int NULL COMMENT '更新配置',
  MODIFY COLUMN `resource_url` varchar(255) NULL COMMENT '资源地址',
  COMMENT = 'app 版本管理数据对象';
