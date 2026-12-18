ALTER TABLE `account_tripartite_purse`
    ADD COLUMN `data_type` int NOT NULL DEFAULT 1 COMMENT '记录类型(1 汇付开户 2 绑定银行卡)';
