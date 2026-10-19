# biz-course 章节观看记录

## 同步链路

查询章节存在 -> 补齐 `courseId/chapterNum` -> 按 `userId + courseChapterId` 查询 -> 已有则累加观看次数，否则新增。

## 异步链路

`bufferWatch` 写 Redis list -> `syncBucketToDb` 批量消费 -> `saveOrUpdateByEvent` 落库。

## 红线

- 章节不存在不能记录。
- 重复观看累加，不得重复插入关系。
- 消费端使用事件携带的 userId，不重新读取当前登录态。
- Redis key、批次、失败处理沿用现有常量和语义，变更需补重试与丢失风险测试。
