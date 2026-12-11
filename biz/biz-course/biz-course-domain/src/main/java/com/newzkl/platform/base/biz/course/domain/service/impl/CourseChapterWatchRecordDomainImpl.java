package com.newzkl.platform.base.biz.course.domain.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterWatchRecordRepository;
import com.newzkl.platform.base.biz.course.domain.service.CourseChapterWatchRecordDomain;
import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterRes;
import com.newzkl.platform.base.biz.course.model.watch.query.CourseChapterWatchRecordQuery;
import com.newzkl.platform.base.biz.course.model.watch.req.CourseChapterWatchRecordReq;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 课程章节观看记录领域服务实现
 *
 * <p>{@code courseNo}/{@code chapterNum} 为冗余字段, 入参未带时由章节回读补齐。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseChapterWatchRecordDomainImpl implements CourseChapterWatchRecordDomain {

    private final CourseChapterWatchRecordRepository courseChapterWatchRecordRepository;
    private final CacheApi cacheApi;

    private final CourseChapterRepository courseChapterRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseChapterWatchRecordRes saveOrUpdate(CourseChapterWatchRecordReq req) {
        CourseChapterRes chapter = courseChapterRepository.detail(req.getCourseChapterId());
        ThrowsException.isNull(chapter, BaseErrorCode.NODATA, "课程章节记录不存在");
        if (req.getCourseId() == null) {
            req.setCourseId(chapter.getCourseId());
        }
        if (req.getChapterNum() == null) {
            req.setChapterNum(chapter.getChapterNum());
        }

        CourseChapterWatchRecordRes exist = courseChapterWatchRecordRepository
                .getByUserIdAndChapterId(req.getUserId(), req.getCourseChapterId());
        if (exist != null) {
            courseChapterWatchRecordRepository.addWatchTimes(exist.getId());
            return courseChapterWatchRecordRepository
                    .getByUserIdAndChapterId(req.getUserId(), req.getCourseChapterId());
        }
        courseChapterWatchRecordRepository.save(req);
        return courseChapterWatchRecordRepository
                .getByUserIdAndChapterId(req.getUserId(), req.getCourseChapterId());
    }

    @Override
    public CourseChapterWatchRecordRes getByUserIdAndChapterId(Long userId, Long courseChapterId) {
        ThrowsException.isNull(userId, BaseErrorCode.PARAM, "用户ID不能为空");
        ThrowsException.isNull(courseChapterId, BaseErrorCode.PARAM, "章节ID不能为空");
        return courseChapterWatchRecordRepository.getByUserIdAndChapterId(userId, courseChapterId);
    }

    @Override
    public IPage<CourseChapterWatchRecordRes> pageQuery(CourseChapterWatchRecordQuery query) {
        return courseChapterWatchRecordRepository.pageList(query);
    }

    @Override
    public List<CourseChapterWatchRecordRes> listWatchedByUserIdAndCourseId(Long userId, Long courseId) {
        ThrowsException.isNull(userId, BaseErrorCode.PARAM, "用户ID不能为空");
        ThrowsException.isNull(courseId, BaseErrorCode.PARAM, "课程ID不能为空");
        return courseChapterWatchRecordRepository.listWatchedByUserIdAndCourseId(userId, courseId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        return batchDelete(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchDelete(List<Long> idList) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "记录主键列表");
        return courseChapterWatchRecordRepository.delete(idList);
    }

    @Override
    public void bufferWatch(CourseChapterRes chapter) {
        cacheApi.pushWatchBuffer(SecurityUtils.getAccountId(), chapter);
    }

    @Override
    public void syncBucketToDb() {
        cacheApi.handlerWatchBuffer(this::saveOrUpdateByEvent);
    }

    /**
     * 按缓冲事件 upsert 观看记录
     *
     * <p>存在则累加观看次数, 否则新增</p>
     *
     * @param req 观看事件
     */
    private void saveOrUpdateByEvent(CourseChapterWatchRecordReq req) {
        ThrowsException.isNull(req.getUserId(), BaseErrorCode.PARAM, "用户ID不能为空");
        ThrowsException.isNull(req.getCourseChapterId(), BaseErrorCode.PARAM, "章节ID不能为空");
        CourseChapterWatchRecordRes exist = courseChapterWatchRecordRepository
                .getByUserIdAndChapterId(req.getUserId(), req.getCourseChapterId());
        if (exist != null) {
            courseChapterWatchRecordRepository.addWatchTimes(exist.getId());
            return;
        }
        courseChapterWatchRecordRepository.save(req);
    }
}
