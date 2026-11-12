-- 交易单行不再冗余链上存证三字段 (存证本体以 block_evidence 表为唯一权威, 冗余副本随需求取消)
ALTER TABLE `order`
  DROP COLUMN `evidence_state`,
  DROP COLUMN `evidence_no`,
  DROP COLUMN `chain_tx_hash`;
