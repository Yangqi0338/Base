UPDATE
  `lecturer`
SET
  `is_top` = 0
WHERE
  `is_top` IS NULL;
ALTER TABLE
  `lecturer`
  MODIFY
  COLUMN `is_top` int NOT NULL DEFAULT 0 COMMENT '是否金牌(0-否, 1-是)[1是|启用,0否|禁用]';
