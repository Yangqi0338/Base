# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| HTTP | LearningContentController | POST /learning/content/collect/{courseId}?isCollect= | courseId + isCollect | 登录态(userId 服务端取) | LearningContentDomain#collect -> CourseCollectRepository | 2026-11-12(源码确认) |
| HTTP | LearningContentController | POST /learning/content/collect/page | LearningCollectQuery | 登录态覆写 accountId/identity | LearningContentDomain#pageCollect -> CourseCollectRepository + CourseRepository | 2026-11-12(源码确认) |
| HTTP | LearningContentController | GET /learning/content/recent?limit= | limit(可选) | 登录态(userId 服务端取) | LearningContentDomain#recentLearning -> CourseChapterWatchRecordRepository + CourseRepository | 2026-11-12(源码确认) |
| HTTP | LearningContentController | POST /learning/content/visible/category/list | List<LearningCategoryContentQuery>(categoryId+limit) | @RoleLimit SUPPLIER/CHANNEL | LearningContentDomain#listCategoryVisibleContent -> CourseRepository#listVisible | 2026-11-23(源码确认) |
| HTTP | LearningCategoryController | GET /learning/category/visible/list | 无 | @RoleLimit SUPPLIER/CHANNEL | LearningCategoryDomain#listCategoryVisible -> CourseCategoryRepository#listEnabledByIdentity | 2026-11-23(源码确认) |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
| MQ | CourseContentVisitConsumer | tag course:content:visit:event / group course-content-visit-message | CourseContentVisitEvent(courseId/accountId/visitTime) | 事件源自 visibleContentDetail 埋点, 无登录态 | LearningContentDomain#recordVisitHeat -> CourseHeatActionRecordRepository + CourseRepository | 2026-11-16(源码确认) |
| Job | CourseHeatDailyIncrementTask | @XxlJob courseHeatDailyIncrement | 无入参 | 无登录态 | @DistributedLock + DuplicationCheckStore 当天防重 -> LearningContentDomain#dailyIncrementHeat -> CourseRepository | 2026-11-16(源码确认) |
