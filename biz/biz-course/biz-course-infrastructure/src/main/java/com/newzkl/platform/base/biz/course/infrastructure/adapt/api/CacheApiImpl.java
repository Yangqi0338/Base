package com.newzkl.platform.base.biz.course.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.course.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayApi;
import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayCommand;
import com.newzkl.platform.base.biz.course.domain.adapt.api.PayResultDTO;
import com.newzkl.platform.base.biz.course.model.chapter.constant.CourseChapterWatchRedisConstant;
import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterRes;
import com.newzkl.platform.base.biz.course.model.watch.req.CourseChapterWatchRecordReq;
import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisListUtil;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Slf4j
@Component("contentCacheApi")
public class CacheApiImpl implements CacheApi {


    /** 单次同步 drain 的事件上限 (防止单次任务处理过多导致长事务) */
    public static final int SYNC_BATCH_SIZE = 1000;


    @Override
    public void pushWatchBuffer(Long accountId, CourseChapterRes chapter) {
        if (chapter == null) {
            return;
        }
        try {
            CourseChapterWatchRecordReq req = new CourseChapterWatchRecordReq();
            req.setUserId(accountId);
            req.setCourseId(chapter.getCourseId());
            req.setCourseChapterId(chapter.getId());
            req.setChapterNum(chapter.getChapterNum());
            RedisListUtil.pushLast(RedisEnum.Key.COURSE_CHAPTER_WATCH_BUCKET.getCode(), JSONUtil.toJsonStr(req));
        } catch (Exception e) {
            log.error("章节观看事件写入缓冲队列失败: chapterId={}, userId={}", chapter.getId(), SecurityUtils.getAccountId(), e);
        }
    }

    @Override
    public CourseChapterWatchRecordReq handlerWatchBuffer(Consumer<CourseChapterWatchRecordReq> consumer) {
        int handled = 0;
        while (handled < SYNC_BATCH_SIZE) {
            String eventJson = RedisListUtil.popFirst(RedisEnum.Key.COURSE_CHAPTER_WATCH_BUCKET.getCode());
            if (StrUtil.isBlank(eventJson)) {
                break;
            }
            CourseChapterWatchRecordReq req = JSONUtil.toBean(eventJson, CourseChapterWatchRecordReq.class);
            handled++;
            try {
                consumer.accept(req);
            } catch (Exception e) {
                log.error("章节观看事件失败, 跳过该条: {}", req, e);
            }
        }
        if (handled > 0) {
            log.info("章节观看缓冲队列同步数据库完成, 本次处理 {} 条", handled);
        }

    }
}
