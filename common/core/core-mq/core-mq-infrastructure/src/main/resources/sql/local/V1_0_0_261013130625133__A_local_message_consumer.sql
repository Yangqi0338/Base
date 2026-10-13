ALTER TABLE
  `local_message_consumer`
ADD
  UNIQUE INDEX `auto_idx_key`(`local_message_id`, `consumer_group`, `del_flag`);
