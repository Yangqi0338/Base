# biz-course 学习内容收藏与最近学习

## 收藏链路

`LearningContentController /learning/content/collect/{courseId}?isCollect=` -> `LearningContentDomainImpl#collect` -> `CourseCollectRepository`(course_collect 表, uk_user_course(user_id, course_id, del_flag))。

- 收藏幂等: 未删行存在即返回; 已删行经 `getDeletedId` + `recover` 复用; 否则插入, identity 固定 PLATFORM。
- 取消收藏为逻辑删除(del_flag 置 NULL)。
- 详情回填: `getContentById`/`visibleContentDetail` 经 `listByUserIdAndCourseIds` 置 `isCollected`。
- 收藏列表: `/learning/content/collect/page`, userId/identity 由 domain 登录态覆写, 内容视图携带 collectTime。

## 最近学习链路

`/learning/content/recent?limit=` -> `recentLearning` -> `CourseChapterWatchRecordRepository#listRecentByUserId`(DAO @Select 按内容聚合 MAX(watch_time) 倒序, join course 过滤 identity=PLATFORM) -> `CourseRepository#listLearningByIds` 组装标题。

- watch_record 不冗余 identity 列, 身份过滤靠 join course 表。
- 观看记录走 Redis 缓冲 + XxlJob 批量落库, 最近学习存在秒级延迟。

## 红线

- userId 一律取当前登录人(`SecurityUtils.getAccountId()`), 不信任入参。
- 收藏/最近学习只覆盖学习中心内容(identity=PLATFORM), 渠道商课程不进。
- content 被删除的内容不进收藏列表与最近学习(records 组装时跳过)。
- course_collect 无标题快照, 展示字段实时 join course。
