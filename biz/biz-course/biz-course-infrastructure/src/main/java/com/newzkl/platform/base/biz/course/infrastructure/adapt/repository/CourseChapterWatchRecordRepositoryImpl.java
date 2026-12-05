package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterWatchRecordRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseChapterWatchRecordDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseChapterWatchRecordDO;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentWatchRes;
import com.newzkl.platform.base.biz.course.model.watch.query.CourseChapterWatchRecordQuery;
import com.newzkl.platform.base.biz.course.model.watch.req.CourseChapterWatchRecordReq;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseWatchStatisticRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisListUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 课程章节观看记录仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class CourseChapterWatchRecordRepositoryImpl extends RepositorySupport implements CourseChapterWatchRecordRepository {

    private final CourseChapterWatchRecordDAO courseChapterWatchRecordDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(CourseChapterWatchRecordReq req) {
        CourseChapterWatchRecordDO recordDO = TransferUtils.transfer(req, CourseChapterWatchRecordDO::new);
        recordDO.setIsWatched(CommonEnum.YesOrNo.YES);
        recordDO.setTotalWatchTimes(1);
        recordDO.setWatchTime(LocalDateTime.now());
        courseChapterWatchRecordDAO.insert(recordDO);
        return recordDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addWatchTimes(Long id) {
        return courseChapterWatchRecordDAO.addWatchTimes(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateDuration(Long userId, Long courseChapterId,
                              int watchDurationDeltaCentisecond, int lastWatchPositionCentisecond) {
        return courseChapterWatchRecordDAO.updateDuration(
                userId, courseChapterId, watchDurationDeltaCentisecond, lastWatchPositionCentisecond);
    }

    @Override
    public CourseChapterWatchRecordRes getByUserIdAndChapterId(Long userId, Long courseChapterId) {
        if (userId == null || courseChapterId == null) {
            return null;
        }
        CourseChapterWatchRecordQuery query = new CourseChapterWatchRecordQuery();
        query.setUserId(userId);
        query.setCourseChapterId(courseChapterId);
        return TransferUtils.transfer(getOne(courseChapterWatchRecordDAO,
                courseChapterWatchRecordDAO.getLw(query)),
                CourseChapterWatchRecordRes::new);
    }

    @Override
    public Page<CourseChapterWatchRecordRes> pageList(CourseChapterWatchRecordQuery query) {
        Page<CourseChapterWatchRecordDO> page = courseChapterWatchRecordDAO.selectPage(
                RepositorySupport.page(query), courseChapterWatchRecordDAO.getLw(query));
        return TransferUtils.transferPage(page, CourseChapterWatchRecordRes.class);
    }

    @Override
    public List<CourseChapterWatchRecordRes> listWatchedByUserIdAndCourseId(Long userId, Long courseId) {
        CourseChapterWatchRecordQuery query = new CourseChapterWatchRecordQuery();
        query.setUserId(userId);
        query.setCourseId(courseId);
        query.setIsWatched(1);
        return TransferUtils.transfers(
                courseChapterWatchRecordDAO.selectList(courseChapterWatchRecordDAO.getLw(query)),
                CourseChapterWatchRecordRes.class);
    }

    @Override
    public List<CourseWatchStatisticRes> batchStatWatchedChapter(Long userId, List<Long> courseIdList) {
        if (userId == null || courseIdList == null || courseIdList.isEmpty()) {
            return Collections.emptyList();
        }
        return courseChapterWatchRecordDAO.batchStatWatchedChapter(userId, courseIdList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertContentVisit(Long userId, Long courseId, String courseNo) {
        if (userId == null || courseId == null) {
            return;
        }
        // 详情访问行与章节观看行共用本表, 以章节列为空区分
        CourseChapterWatchRecordDO exist = getOne(courseChapterWatchRecordDAO,
                new BaseLambdaQueryWrapper<CourseChapterWatchRecordDO>()
                        .notNullEq(CourseChapterWatchRecordDO::getUserId, userId)
                        .notNullEq(CourseChapterWatchRecordDO::getCourseId, courseId)
                        .isNull(CourseChapterWatchRecordDO::getCourseChapterId));
        if (exist != null) {
            courseChapterWatchRecordDAO.update(null, new BaseLambdaQueryWrapper<CourseChapterWatchRecordDO>()
                    .notNullEq(CourseChapterWatchRecordDO::getId, exist.getId())
                    .toUpdate()
                    .setSql("watch_time = NOW()")
                    .setSql("total_watch_times = total_watch_times + 1"));
            return;
        }
        CourseChapterWatchRecordDO recordDO = new CourseChapterWatchRecordDO();
        recordDO.setUserId(userId);
        recordDO.setCourseId(courseId);
        recordDO.setCourseNo(courseNo);
        recordDO.setIsWatched(CommonEnum.YesOrNo.NO);
        recordDO.setTotalWatchTimes(1);
        recordDO.setWatchTime(LocalDateTime.now());
        courseChapterWatchRecordDAO.insert(recordDO);
    }

    @Override
    public List<LearningRecentWatchRes> listRecentByUserId(Long userId, AccountEnum.Identity identity, Integer limit) {
        if (userId == null || identity == null || limit == null || limit <= 0) {
            return Collections.emptyList();
        }
        return courseChapterWatchRecordDAO.listRecentByUserId(userId, identity.getCode(), limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(List<Long> idList) {
        return courseChapterWatchRecordDAO.deleteByIds(idList) > 0;
    }
}
