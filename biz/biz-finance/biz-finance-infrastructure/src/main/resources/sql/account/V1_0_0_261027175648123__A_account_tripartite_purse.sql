ALTER TABLE
  `account_tripartite_purse`
ADD
  COLUMN `purse_ext` json NULL COMMENT '开户资料影像' AFTER `commit_info`;
