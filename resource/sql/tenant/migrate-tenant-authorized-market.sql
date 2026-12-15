-- 总平台手工迁移，MySQL 8.0 / InnoDB。分段执行，先读同名说明。
-- 独占维护窗口、全新专用连接、遇错即停。禁止自动重连或遇错继续。
-- A 只读业务表。默认不放行 B。C 核对后人工 COMMIT 或 ROLLBACK。
SET @ta_apply = 0, @ta_ok = 0;
SELECT DATABASE() AS target_db, VERSION() AS db_version, @@session.sql_mode AS sql_mode;
SELECT table_name, engine FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_name IN ('tenant','channel','config_channel','market','market_relation');
SHOW CREATE TABLE `config_channel`;
SHOW CREATE TABLE `market`;
SHOW CREATE TABLE `market_relation`;

-- A. 在同一事务内生成计划。临时表随连接释放，不重复使用会话。
SET TRANSACTION ISOLATION LEVEL REPEATABLE READ;
START TRANSACTION WITH CONSISTENT SNAPSHOT;
CREATE TEMPORARY TABLE ta_issue (reason VARCHAR(64) NOT NULL, subject_id BIGINT NULL) ENGINE=InnoDB;
INSERT INTO ta_issue
SELECT 'require_five_innodb_tables', NULL FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_name IN ('tenant','channel','config_channel','market','market_relation')
  AND engine = 'InnoDB' HAVING COUNT(*) <> 5;

-- TenantDAO.selectByChannelId 是身份依据。反向字段缺失列为提示，明确冲突则阻断。
INSERT INTO ta_issue
SELECT 'tenant_without_active_channel', t.id FROM `tenant` t
LEFT JOIN `channel` c ON c.id = t.channel_id AND c.del_flag = 0
WHERE t.del_flag = 0 AND (c.id IS NULL OR c.id <= 0);
INSERT INTO ta_issue
SELECT 'multiple_tenants_for_channel', channel_id FROM `tenant`
WHERE del_flag = 0 GROUP BY channel_id HAVING COUNT(*) > 1;
INSERT INTO ta_issue
SELECT 'conflicting_channel_tenant', c.id FROM `channel` c
LEFT JOIN `tenant` t ON t.id = c.tenant_id AND t.channel_id = c.id AND t.del_flag = 0
WHERE c.del_flag = 0 AND c.tenant_id IS NOT NULL AND t.id IS NULL;
SELECT t.id AS tenant_missing_reverse_link, t.channel_id FROM `tenant` t
JOIN `channel` c ON c.id = t.channel_id AND c.del_flag = 0
WHERE t.del_flag = 0 AND c.tenant_id IS NULL;

-- 聚合仅为暴露多条配置，不在重复行中选优。已删配置不复活。
CREATE TEMPORARY TABLE ta_scope (
    channel_id BIGINT PRIMARY KEY, cfg_count BIGINT NOT NULL, cfg_id BIGINT,
    old_scope INT, new_scope INT NOT NULL
) ENGINE=InnoDB;
INSERT INTO ta_scope (channel_id, cfg_count, cfg_id, old_scope, new_scope)
SELECT c.id AS channel_id, COUNT(f.id) AS cfg_count, MIN(f.id) AS cfg_id,
       MIN(f.pallet_scope) AS old_scope,
       CASE WHEN MIN(f.pallet_scope) IN (2,4) THEN 4 ELSE 3 END AS new_scope
FROM `channel` c LEFT JOIN config_channel f ON f.channel_id = c.id AND f.del_flag = 0
WHERE c.del_flag = 0 AND EXISTS (
    SELECT 1 FROM `tenant` t WHERE t.channel_id = c.id AND t.del_flag = 0
) GROUP BY c.id;
INSERT INTO ta_issue
SELECT 'duplicate_or_unknown_scope', channel_id FROM ta_scope
WHERE cfg_count > 1 OR old_scope NOT IN (1,2,3,4);

-- 仅有效 GENERAL 且至少一个租户绑定。无法解析的渠道不能计作内部渠道。
CREATE TEMPORARY TABLE ta_market (
    old_id BIGINT PRIMARY KEY, old_bind_num INT, tenant_n BIGINT NOT NULL,
    internal_n BIGINT NOT NULL, new_id BIGINT
) ENGINE=InnoDB;
INSERT INTO ta_market (old_id, old_bind_num, tenant_n, internal_n)
SELECT m.id AS old_id, m.sub_bind_num AS old_bind_num,
       COUNT(s.channel_id) AS tenant_n, COUNT(*) - COUNT(s.channel_id) AS internal_n
FROM market m JOIN market_relation r ON r.market_id = m.id AND r.relation_type = 1
LEFT JOIN ta_scope s ON s.channel_id = r.target_id
WHERE m.del_flag = 0 AND m.market_type = 'GENERAL'
GROUP BY m.id, m.sub_bind_num HAVING COUNT(s.channel_id) > 0;

-- 原关系快照。MarketRelationDO 继承 BaseCreatorDO，无 del_flag / update_time。
CREATE TEMPORARY TABLE ta_rel LIKE market_relation;
INSERT INTO ta_rel (id, market_id, target_id, relation_type, `expand`, creator_id, create_time)
SELECT r.id, r.market_id, r.target_id, r.relation_type, r.`expand`, r.creator_id, r.create_time
FROM market_relation r JOIN ta_market p ON p.old_id = r.market_id;
INSERT INTO ta_issue
SELECT 'invalid_relation_or_missing_channel', r.id FROM ta_rel r
LEFT JOIN `channel` c ON c.id = r.target_id AND c.del_flag = 0
WHERE r.target_id IS NULL OR r.relation_type IS NULL OR r.relation_type NOT IN (1,2,3,4)
   OR (r.relation_type = 1 AND c.id IS NULL);
INSERT INTO ta_issue
SELECT 'duplicate_relation_in_market', market_id FROM ta_rel
GROUP BY market_id, relation_type, target_id HAVING COUNT(*) > 1;

-- 每个缺配置渠道、混合市场和待复制关系各需一个新 ID。源关系 ID 可以为负。
CREATE TEMPORARY TABLE ta_need (
    kind CHAR(1) NOT NULL, src_id BIGINT NOT NULL, PRIMARY KEY (kind, src_id)
) ENGINE=InnoDB;
INSERT INTO ta_need SELECT 'C', channel_id FROM ta_scope WHERE cfg_count = 0;
INSERT INTO ta_need SELECT 'M', old_id FROM ta_market WHERE internal_n > 0;
INSERT INTO ta_need SELECT 'R', r.id FROM ta_rel r JOIN ta_market p ON p.old_id = r.market_id
WHERE p.internal_n > 0 AND r.relation_type IN (2,3,4);
CREATE TEMPORARY TABLE ta_pool (id BIGINT PRIMARY KEY) ENGINE=InnoDB;

SELECT reason, subject_id FROM ta_issue ORDER BY reason, subject_id;
SELECT cfg_count, old_scope, new_scope, COUNT(*) AS channels FROM ta_scope GROUP BY cfg_count, old_scope, new_scope;
SELECT * FROM ta_market ORDER BY old_id;
SELECT kind, COUNT(*) AS required_ids FROM ta_need GROUP BY kind;
SELECT COUNT(*) AS total_required_ids FROM ta_need;
-- 仅提示。范围 4 依赖授权，人工核查绑定缺失和已铺货的市场引用。
SELECT s.channel_id AS scope4_without_authorized_market FROM ta_scope s
WHERE s.new_scope = 4 AND NOT EXISTS (
    SELECT 1 FROM market_relation r JOIN market m ON m.id = r.market_id AND m.del_flag = 0
    WHERE r.relation_type = 1 AND r.target_id = s.channel_id AND m.market_type IN ('GENERAL','AUTHORIZED')
);
SELECT g.market_id, g.channel_id, COUNT(*) AS listings FROM store_goods g
JOIN ta_market p ON p.old_id = g.market_id AND p.internal_n > 0
JOIN ta_scope s ON s.channel_id = g.channel_id
WHERE g.del_flag = 0 GROUP BY g.market_id, g.channel_id;

-- 停在这里。仅预检时 ROLLBACK 并断开。正式迁移时在当前会话单独装入已保留的正数雪花 ID：
-- INSERT INTO ta_pool (id) VALUES (...), (...);  -- 数量必须精确，零个时跳过
-- SET @ta_apply = 1;                            -- 确认备份、预检、停写后单独执行

-- B. 按稳定顺序分配，不假设连续号段，不复用历史或逻辑删除主键。
CREATE TEMPORARY TABLE ta_map (
    kind CHAR(1) NOT NULL, src_id BIGINT NOT NULL, new_id BIGINT NOT NULL UNIQUE,
    PRIMARY KEY (kind, src_id)
) ENGINE=InnoDB;
INSERT INTO ta_map (kind, src_id, new_id)
SELECT n.kind, n.src_id, i.id AS new_id
FROM (SELECT kind, src_id, ROW_NUMBER() OVER (ORDER BY kind, src_id) AS seq FROM ta_need) n
JOIN (SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS seq FROM ta_pool) i ON i.seq = n.seq;
INSERT INTO ta_issue
SELECT 'invalid_or_used_id', i.id FROM ta_pool i
WHERE i.id <= 0 OR EXISTS (SELECT 1 FROM config_channel f WHERE f.id = i.id)
   OR EXISTS (SELECT 1 FROM market m WHERE m.id = i.id)
   OR EXISTS (SELECT 1 FROM market_relation r WHERE r.id = i.id)
   OR EXISTS (SELECT 1 FROM market_relation r WHERE r.market_id = i.id)
   OR EXISTS (SELECT 1 FROM store_goods g WHERE g.market_id = i.id);
UPDATE ta_market p JOIN ta_map a ON a.kind = 'M' AND a.src_id = p.old_id SET p.new_id = a.new_id;
INSERT INTO ta_issue
SELECT 'id_pool_size_mismatch', NULL WHERE (SELECT COUNT(*) FROM ta_pool) <> (SELECT COUNT(*) FROM ta_need);
SET @ta_ok = (@ta_apply = 1 AND NOT EXISTS (SELECT 1 FROM ta_issue)
              AND (SELECT COUNT(*) FROM ta_map) = (SELECT COUNT(*) FROM ta_need)
              AND NOT EXISTS (SELECT 1 FROM ta_market WHERE internal_n > 0 AND new_id IS NULL));
SELECT @ta_ok AS write_enabled;
SELECT * FROM ta_issue;
-- 留存以下四组清单及执行结果，供核对和回滚使用。临时表本身不能充当备份。
SELECT * FROM ta_map ORDER BY kind, src_id;
SELECT * FROM ta_scope ORDER BY channel_id;
SELECT * FROM ta_market ORDER BY old_id;
SELECT b.id, b.market_id, b.target_id FROM ta_rel b JOIN ta_scope s ON s.channel_id = b.target_id
WHERE b.relation_type = 1 ORDER BY b.id;

-- 已有配置只改范围，保留费率、审计字段和已经迁好的 3/4。
UPDATE config_channel f JOIN ta_scope s ON s.cfg_id = f.id AND s.channel_id = f.channel_id
SET f.pallet_scope = s.new_scope
WHERE @ta_ok = 1 AND f.del_flag = 0 AND (f.pallet_scope IS NULL OR f.pallet_scope IN (1,2));
INSERT INTO config_channel (id, channel_id, pallet_scope, creator_id, create_time, update_time, del_flag)
SELECT a.new_id, s.channel_id, 3, 0, NOW(), NOW(), 0
FROM ta_scope s JOIN ta_map a ON a.kind = 'C' AND a.src_id = s.channel_id
WHERE @ta_ok = 1 AND s.cfg_count = 0;

-- 混合市场复制描述和商品范围。新市场无历史销量，原市场保留历史销售数据。
INSERT INTO market (id, market_name, market_logo, market_desc, category_id, goods_num, sub_bind_num,
                    sell_num, sell_amount, market_type, creator_id, create_time, update_time, del_flag)
SELECT p.new_id, m.market_name, m.market_logo, m.market_desc, m.category_id,
       (SELECT COUNT(*) FROM ta_rel r WHERE r.market_id = m.id AND r.relation_type = 2),
       p.tenant_n, 0, 0, 'AUTHORIZED', m.creator_id, NOW(), NOW(), 0
FROM market m JOIN ta_market p ON p.old_id = m.id
WHERE @ta_ok = 1 AND p.internal_n > 0 AND m.del_flag = 0 AND m.market_type = 'GENERAL';
INSERT INTO market_relation (id, market_id, target_id, relation_type, `expand`, creator_id, create_time)
SELECT a.new_id, p.new_id, r.target_id, r.relation_type, r.`expand`, r.creator_id, r.create_time
FROM ta_rel r JOIN ta_market p ON p.old_id = r.market_id
JOIN ta_map a ON a.kind = 'R' AND a.src_id = r.id
WHERE @ta_ok = 1 AND p.internal_n > 0 AND r.relation_type IN (2,3,4);
-- 保留原绑定 ID、扩展和审计信息。内部绑定及原 2/3/4 关系均留在原市场。
UPDATE market_relation r JOIN ta_rel b ON b.id = r.id AND b.market_id = r.market_id
JOIN ta_market p ON p.old_id = b.market_id JOIN ta_scope s ON s.channel_id = b.target_id
SET r.market_id = p.new_id
WHERE @ta_ok = 1 AND p.internal_n > 0 AND b.relation_type = 1 AND r.relation_type = 1 AND r.target_id = b.target_id;
UPDATE market m JOIN ta_market p ON p.old_id = m.id
SET m.market_type = IF(p.internal_n = 0, 'AUTHORIZED', 'GENERAL'),
    m.sub_bind_num = IF(p.internal_n = 0, p.tenant_n, p.internal_n)
WHERE @ta_ok = 1 AND m.del_flag = 0 AND m.market_type = 'GENERAL';
SET @ta_ok = 0, @ta_apply = 0;

-- C. 每项均应返回零行。任一异常、SQL 错误、警告或 write_enabled <> 1 均 ROLLBACK。
-- 每个租户恰一条有效配置，主键及范围与计划相同。
SELECT s.channel_id, s.new_scope, COUNT(f.id) AS actual_count, MIN(f.pallet_scope) AS actual_scope
FROM ta_scope s LEFT JOIN ta_map a ON a.kind = 'C' AND a.src_id = s.channel_id
LEFT JOIN config_channel f ON f.channel_id = s.channel_id AND f.del_flag = 0
GROUP BY s.channel_id, s.new_scope, s.cfg_id, a.new_id
HAVING COUNT(f.id) <> 1 OR NOT (MIN(f.pallet_scope) <=> s.new_scope)
    OR NOT (MIN(f.id) <=> COALESCE(s.cfg_id, a.new_id));

-- 有效普通市场不再绑定租户。原市场和新市场的类型、绑定数、复制商品数符合计划。
SELECT r.id AS leftover_binding, r.market_id, r.target_id FROM market_relation r
JOIN market m ON m.id = r.market_id AND m.del_flag = 0 AND m.market_type = 'GENERAL'
JOIN ta_scope s ON s.channel_id = r.target_id WHERE r.relation_type = 1;
SELECT p.old_id, p.new_id FROM ta_market p
LEFT JOIN market m ON m.id = p.old_id AND m.del_flag = 0
LEFT JOIN market n ON n.id = p.new_id AND n.del_flag = 0
WHERE m.id IS NULL OR NOT (m.market_type <=> IF(p.internal_n = 0, 'AUTHORIZED', 'GENERAL'))
   OR NOT (m.sub_bind_num <=> IF(p.internal_n = 0, p.tenant_n, p.internal_n))
   OR (p.internal_n > 0 AND (n.id IS NULL OR NOT (n.market_type <=> 'AUTHORIZED')
       OR NOT (n.sub_bind_num <=> p.tenant_n)
       OR NOT (n.goods_num <=> (SELECT COUNT(*) FROM ta_rel b WHERE b.market_id = p.old_id AND b.relation_type = 2))));

-- 全部原关系逐 ID 比较。只有混合市场的租户绑定允许改变 market_id。
SELECT b.id AS changed_original FROM ta_rel b JOIN ta_market p ON p.old_id = b.market_id
LEFT JOIN ta_scope s ON b.relation_type = 1 AND s.channel_id = b.target_id
LEFT JOIN market_relation r ON r.id = b.id
WHERE r.id IS NULL OR NOT (r.market_id <=> IF(s.channel_id IS NOT NULL AND p.internal_n > 0, p.new_id, p.old_id))
   OR NOT (r.relation_type <=> b.relation_type) OR NOT (r.target_id <=> b.target_id)
   OR NOT (r.`expand` <=> b.`expand`) OR NOT (r.creator_id <=> b.creator_id) OR NOT (r.create_time <=> b.create_time);
SELECT b.id AS bad_copy FROM ta_rel b JOIN ta_market p ON p.old_id = b.market_id
LEFT JOIN ta_map a ON a.kind = 'R' AND a.src_id = b.id
LEFT JOIN market_relation r ON r.id = a.new_id
WHERE p.internal_n > 0 AND b.relation_type IN (2,3,4)
  AND (r.id IS NULL OR NOT (r.market_id <=> p.new_id) OR NOT (r.target_id <=> b.target_id)
       OR NOT (r.relation_type <=> b.relation_type) OR NOT (r.`expand` <=> b.`expand`)
       OR NOT (r.creator_id <=> b.creator_id) OR NOT (r.create_time <=> b.create_time));
-- 补查多余关系，含误复制到授权市场的内部绑定。
SELECT p.old_id, p.new_id FROM ta_market p
WHERE p.internal_n > 0 AND
    (SELECT COUNT(*) FROM market_relation r WHERE r.market_id = p.new_id)
    <> p.tenant_n + (SELECT COUNT(*) FROM ta_rel b WHERE b.market_id = p.old_id AND b.relation_type IN (2,3,4));

-- 人工核对并保存清单后，在原连接单独选择 COMMIT 或 ROLLBACK，随后断开连接。
