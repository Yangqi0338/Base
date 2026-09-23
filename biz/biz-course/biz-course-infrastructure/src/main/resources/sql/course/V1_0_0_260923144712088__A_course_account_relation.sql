ALTER TABLE
  `course_account_relation` MODIFY COLUMN `course_id` bigint NULL COMMENT '课程ID',
  MODIFY COLUMN `account_id` bigint NULL COMMENT '用户账号ID',
  MODIFY COLUMN `identity` int NULL COMMENT '用户身份[1平台管理员,2平台员工,1000会员,1001供应商,1002渠道商,1003服务商,1004脉脉通渠道商]',
  MODIFY COLUMN `course_no` varchar(255) NULL COMMENT '课程编号',
  COMMENT = '课程-用户拥有关系 (中间表)

<p>记录用户已购买/拥有的课程。courseId + accountId + identity 联合唯一。
物理主键为雪花ID, 业务查询按联合索引。</p>';
