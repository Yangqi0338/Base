ALTER TABLE
  `settle_order_wait`
ADD
  COLUMN `source_settle_record_id` bigint NULL COMMENT '原结算单ID

<p>仅 type=2 售后冲正行使用: 记录被冲正的那张结算单, 结算 job 生成反向结算单时
据此回填 {@code settle_record.reverse_of_record_id}。正向待结算行为 null。</p>' AFTER `settle_record_id`,
ADD
  INDEX `auto_idx_settle_order_wait_source_settle_record_id`(`source_settle_record_id`) COMMENT '原结算单ID

<p>仅 type=2 售后冲正行使用: 记录被冲正的那张结算单, 结算 job 生成反向结算单时
据此回填 {@code settle_record.reverse_of_record_id}。正向待结算行为 null。</p>';
