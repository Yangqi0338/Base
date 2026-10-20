ALTER TABLE
  `local_message` MODIFY COLUMN `delay_time_level` int NULL COMMENT 'RocketMQ 延迟级别, 空表示不延迟

<p>落库以便补偿任务按原延迟级别重发, 避免延迟消息失败后立即重投导致提前执行;
级别码由 {@link MQEnum.DelayTimeLevel} 的 {@code @EnumValue} 映射, 列值 1-18 不变</p>';
