-- SKU 增加体积、重量、库存字段
-- version: 1.0.1-SNAPSHOT
-- date: 2026-11-09

ALTER TABLE sku
    ADD COLUMN IF NOT EXISTS weight  DECIMAL(10, 3)  NULL    COMMENT '重量（千克）；运费按重量计费时使用',
    ADD COLUMN IF NOT EXISTS volume  DECIMAL(10, 6)  NULL    COMMENT '体积（m³）；运费按体积计费时使用',
    ADD COLUMN IF NOT EXISTS stock   INT         NOT NULL DEFAULT 0 COMMENT '库存数量；支付成功后原子扣减，不做超卖校验';
