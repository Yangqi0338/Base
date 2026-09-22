CREATE TABLE `course_account_relation` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `course_id` bigint NULL COMMENT '课程ID',
  `account_id` bigint NULL COMMENT '用户账号ID',
  `identity` int NULL COMMENT '用户身份[1平台管理员,2平台员工,1000会员,1001供应商,1002渠道商,1003服务商,1004脉脉通渠道商]',
  `course_no` varchar(255) NULL COMMENT '课程编号',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_account_course`(`account_id`, `course_id`),
  INDEX `auto_idx_course`(`course_id`),
  UNIQUE INDEX `auto_idx_course_account_identity`(`course_id`, `account_id`, `identity`)
) COMMENT = '课程-用户拥有关系 (中间表)

<p>记录用户已购买/拥有的课程。courseId + accountId + identity 联合唯一。
物理主键为雪花ID, 业务查询按联合索引。</p>';
