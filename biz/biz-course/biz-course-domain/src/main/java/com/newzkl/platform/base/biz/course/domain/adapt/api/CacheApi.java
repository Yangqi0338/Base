package com.newzkl.platform.base.biz.course.domain.adapt.api;

import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterRes;
import com.newzkl.platform.base.biz.course.model.watch.req.CourseChapterWatchRecordReq;

import java.util.function.Consumer;

/**
 * 缓存端点
 *
 * @author KC
 */
public interface CacheApi {

    /**
     * 课程章节观看记录
     *
     * @param chapter 课程章节
     */
    void pushWatchBuffer(Long accountId, CourseChapterRes chapter);

    /**
     * 获取课程章节观看记录
     *
     * @param consumer 消费者
     */
    CourseChapterWatchRecordReq handlerWatchBuffer(Consumer<CourseChapterWatchRecordReq> consumer);
}
