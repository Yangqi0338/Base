-- Existing market goods have positive Snowflake ids. Each market/category pair has a distinct
-- first goods relation, so its negative id provides a deterministic backfill key.
INSERT INTO market_relation (id, market_id, target_id, relation_type, creator_id, create_time)
SELECT -MIN(mgr.id), mgr.market_id, sp.category_id, 4, COALESCE(MIN(mgr.creator_id), 0), CURRENT_TIMESTAMP
FROM market_relation mgr
JOIN market m ON m.id = mgr.market_id AND m.del_flag = 0
JOIN spu sp ON sp.id = mgr.target_id AND sp.del_flag = 0
JOIN spu_category c ON c.id = sp.category_id AND c.del_flag = 0
WHERE mgr.relation_type = 2 AND mgr.id > 0
  AND NOT EXISTS (
    SELECT 1 FROM market_relation category_relation
    WHERE category_relation.market_id = mgr.market_id
      AND category_relation.relation_type = 4
      AND category_relation.target_id = sp.category_id
  )
GROUP BY mgr.market_id, sp.category_id;
