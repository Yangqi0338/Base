-- 学习中心: 阅读量列下线, 访问统计口径统一由 plugin-bi 访问宽表承载
ALTER TABLE `course`
    DROP COLUMN `read_count`;
