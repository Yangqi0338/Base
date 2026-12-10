-- ============================================================
-- 租户分发初始化数据表（init_*）重置脚本
--
-- 用途：
--   1. 以当前版本的真实业务表结构创建 init_* 种子表；
--   2. 写入 KXWL 基线角色/权限/字典，以及租户、管理员、渠道、钱包的模板行；
--   3. 供 TenantInitSeedSqlBuilder 在租户分发时读取，替换企业字段后生成 init.sql。
--
-- 注意：
--   1. 必须在应用启动、AutoTable 已建好真实业务表之后执行；
--   2. 重新执行会 DROP 并重建所有 init_* 表，手工修改会被覆盖；
--   3. init_* 表由业务库维护，不要打进 Flyway 自动迁移。
-- ============================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `init_tenant`;
DROP TABLE IF EXISTS `init_dict`;
DROP TABLE IF EXISTS `init_account`;
DROP TABLE IF EXISTS `init_account_purse`;
DROP TABLE IF EXISTS `init_channel`;
DROP TABLE IF EXISTS `init_role`;
DROP TABLE IF EXISTS `init_permission`;
DROP TABLE IF EXISTS `init_permission_relation`;

CREATE TABLE `init_tenant` LIKE `tenant`;
CREATE TABLE `init_dict` LIKE `dict`;
CREATE TABLE `init_account` LIKE `account`;
CREATE TABLE `init_account_purse` LIKE `account_purse`;
CREATE TABLE `init_channel` LIKE `channel`;
CREATE TABLE `init_role` LIKE `role`;
CREATE TABLE `init_permission` LIKE `permission`;
CREATE TABLE `init_permission_relation` LIKE `permission_relation`;

START TRANSACTION;

-- ------------------------------------------------------------
-- 1. 租户模板：id/name/code/request_domain 由分发时替换
-- ------------------------------------------------------------
INSERT INTO `init_tenant` (`id`, `name`, `code`, `request_domain`, `creator_id`,
                           `del_flag`, `create_time`, `update_time`)
VALUES (0, '', '', '', 0, 0, NOW(), NOW());

-- ------------------------------------------------------------
-- 2. 字典基线：只放通用配置，企业专属配置（银行、域名、联系方式等）不复制
-- ------------------------------------------------------------
INSERT INTO `init_dict` (`id`, `code`, `value`, `desc`, `creator_id`,
                         `del_flag`, `create_time`, `update_time`)
SELECT `id`, `code`, `value`, `desc`, 0, 0, NOW(), NOW()
FROM `dict`
WHERE COALESCE(`del_flag`, 0) = 0
  AND `code` IN (1002, 1004, 1005, 1006, 1011);

-- 总平台页面名称/背景图配置：value 由分发时按租户名称生成
INSERT INTO `init_dict` (`id`, `code`, `value`, `desc`, `creator_id`,
                         `del_flag`, `create_time`, `update_time`)
VALUES (1003, 1003, '{"name":"","path":""}', '总平台页面名称背景图配置', 0, 0, NOW(), NOW());

-- ------------------------------------------------------------
-- 3. 管理员账号模板：id/nickname/username/password 由分发时替换
-- ------------------------------------------------------------
INSERT INTO `init_account` (`id`, `client`, `pid`, `pid_list`, `main_account_id`,
                            `nickname`, `username`, `password`, `state`, `identity_list`,
                            `creator_id`, `del_flag`, `create_time`, `update_time`)
VALUES (0, 'admin', 0, '0,', 0, '', 'admin', '', 1, '1', 0, 0, NOW(), NOW());

-- ------------------------------------------------------------
-- 4. 钱包模板：总账 + 采购金，account_id 由分发时替换为租户 ID
-- ------------------------------------------------------------
INSERT INTO `init_account_purse` (`id`, `account_id`, `purse_type`, `account_type`,
                                  `amount`, `term_amount`, `total_amount`,
                                  `creator_id`, `del_flag`, `create_time`, `update_time`)
VALUES (0, 0, 0, 2, 0, 0, 0, 0, 0, NOW(), NOW()),
       (1, 0, 2, 2, 0, 0, 0, 0, 0, NOW(), NOW());

-- ------------------------------------------------------------
-- 5. 渠道模板：id/name 由分发时替换为租户 ID/名称
-- ------------------------------------------------------------
INSERT INTO `init_channel` (`id`, `name`, `state`, `store_permission`,
                            `creator_id`, `del_flag`, `create_time`, `update_time`)
VALUES (0, '', 2, 0, 0, 0, NOW(), NOW());

-- ------------------------------------------------------------
-- 6. 角色基线：KXWL 初始化的 13 个角色
-- ------------------------------------------------------------
INSERT INTO `init_role`
SELECT *
FROM `role`
WHERE COALESCE(`del_flag`, 0) = 0
  AND (
        (`client` = 'admin' AND `code` IN ('SUPER_ADMIN', 'operation', 'development', 'tourists'))
     OR (`client` = 'channel' AND `code` IN ('SUPER_ADMIN', 'CCTV'))
     OR (`client` = 'mmt_channel' AND `code` IN ('SUPER_ADMIN', 'development', 'Operation'))
     OR (`client` = 'partner' AND `code` = 'SUPER_ADMIN')
     OR (`client` = 'supplier' AND `code` IN ('SUPER_ADMIN', 'test'))
     OR (`client` = 'user' AND `code` = 'SUPER_ADMIN')
  );

-- ------------------------------------------------------------
-- 7. 权限基线：当前版本全部有效权限，保证新增菜单/按钮可用
-- ------------------------------------------------------------
INSERT INTO `init_permission`
SELECT *
FROM `permission`
WHERE COALESCE(`del_flag`, 0) = 0;

-- ------------------------------------------------------------
-- 8. 角色-权限关系基线：只保留上述 13 个角色的关系
-- ------------------------------------------------------------
INSERT INTO `init_permission_relation`
SELECT *
FROM `permission_relation`
WHERE COALESCE(`del_flag`, 0) = 0
  AND `type` = 'ROLE_PERMISSION'
  AND (
        (`client` = 'admin' AND `source` IN ('SUPER_ADMIN', 'operation', 'development', 'tourists'))
     OR (`client` = 'channel' AND `source` IN ('SUPER_ADMIN', 'CCTV'))
     OR (`client` = 'mmt_channel' AND `source` IN ('SUPER_ADMIN', 'development', 'Operation'))
     OR (`client` = 'partner' AND `source` = 'SUPER_ADMIN')
     OR (`client` = 'supplier' AND `source` IN ('SUPER_ADMIN', 'test'))
     OR (`client` = 'user' AND `source` = 'SUPER_ADMIN')
  );

-- 管理员-角色关系模板：id/source 由分发时替换
INSERT INTO `init_permission_relation` (`id`, `client`, `type`, `source`, `target`, `origin`,
                                        `creator_id`, `del_flag`, `create_time`, `update_time`)
VALUES (0, 'admin', 'ACCOUNT_ROLE', '0', 'SUPER_ADMIN', 'DIRECT', 0, 0, NOW(), NOW());

COMMIT;
