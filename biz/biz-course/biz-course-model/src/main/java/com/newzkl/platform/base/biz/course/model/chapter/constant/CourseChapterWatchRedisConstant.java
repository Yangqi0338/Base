package com.newzkl.platform.base.biz.course.model.chapter.constant;

/**
 * 课程章节观看统计常量
 *
 * @author KC
 */
public final class CourseChapterWatchRedisConstant {

    /** 定时同步任务锁等待时间 (秒): 获取不到直接放弃, 避免阻塞 */
    public static final int SYNC_TASK_LOCK_WAIT = 0;

    /** 定时同步任务锁过期时间 (秒): 足够单次批量同步执行 */
    public static final int SYNC_TASK_LOCK_EXPIRE = 60;

    /** 单次同步 drain 的事件上限 (防止单次任务处理过多导致长事务) */
    public static final int SYNC_BATCH_SIZE = 1000;

    private CourseChapterWatchRedisConstant() {
    }
}
