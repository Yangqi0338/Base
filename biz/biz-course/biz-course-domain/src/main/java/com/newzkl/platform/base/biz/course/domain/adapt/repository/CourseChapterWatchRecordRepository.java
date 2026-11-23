package com.newzkl.platform.base.biz.course.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentWatchRes;
import com.newzkl.platform.base.biz.course.model.watch.query.CourseChapterWatchRecordQuery;
import com.newzkl.platform.base.biz.course.model.watch.req.CourseChapterWatchRecordReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseWatchStatisticRes;

import java.util.List;

/**
 * 课程章节观看记录仓储端口
 *
 * @author KC
 */
public interface CourseChapterWatchRecordRepository {

    /**
     * 新增观看记录
     *
     * @param req 观看记录请求
     * @return 记录主键
     */
    Long save(CourseChapterWatchRecordReq req);

    /**
     * 累加观看次数并刷新观看时间
     *
     * @param id 记录主键
     * @return 是否更新成功
     */
    boolean addWatchTimes(Long id);

    /**
     * 更新累计观看时长与上次播放位置
     *
     * <p>采用累加语义: {@code watchDurationCentisecond} 在原值基础上加上增量;
     * {@code lastWatchPositionCentisecond} 直接覆盖为最新值。</p>
     *
     * @param userId                       用户ID
     * @param courseChapterId              章节ID
     * @param watchDurationDeltaCentisecond 本次增量时长, 单位百分秒
     * @param lastWatchPositionCentisecond 最新播放位置, 单位百分秒
     * @return 影响行数
     */
    int updateDuration(Long userId, Long courseChapterId,
                       int watchDurationDeltaCentisecond, int lastWatchPositionCentisecond);

    /**
     * 按用户与章节查观看记录
     *
     * @param userId          用户ID
     * @param courseChapterId 章节ID
     * @return 观看记录, 不存在返回 null
     */
    CourseChapterWatchRecordRes getByUserIdAndChapterId(Long userId, Long courseChapterId);

    /**
     * 分页查观看记录
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<CourseChapterWatchRecordRes> pageList(CourseChapterWatchRecordQuery query);

    /**
     * 查用户在某课程下已观看的章节记录
     *
     * @param userId   用户ID
     * @param courseId 课程ID
     * @return 记录列表, 永远非 null
     */
    List<CourseChapterWatchRecordRes> listWatchedByUserIdAndCourseId(Long userId, Long courseId);

    /**
     * 批量统计用户在多个课程下的已观看章节数
     *
     * @param userId       用户ID
     * @param courseIdList 课程ID列表
     * @return 统计列表, 永远非 null
     */
    List<CourseWatchStatisticRes> batchStatWatchedChapter(Long userId, List<Long> courseIdList);

    /**
     * 记录用户对学习内容的访问
     *
     * <p>详情访问即学习, 复用观看记录表: 用户×内容(章节列空)一行, 已有行刷新最近学习时间并累加观看次数,
     * 无行新增; isWatched 固定未观看, 不进章节观看统计</p>
     *
     * @param userId   学余人账号ID
     * @param courseId 内容主键
     * @param courseNo 内容编码, 冗余落库
     */
    void upsertContentVisit(Long userId, Long courseId, String courseNo);

    /**
     * 按内容聚合查用户最近观看的内容列表, 按最近观看时间倒序
     *
     * @param userId   用户ID
     * @param identity 内容身份口径
     * @param limit    返回条数上限
     * @return 最近观看统计列表, 永远非 null
     */
    List<LearningRecentWatchRes> listRecentByUserId(Long userId, AccountEnum.Identity identity, Integer limit);

    /**
     * 逻辑删除观看记录
     *
     * @param idList 记录主键列表
     * @return 是否删除成功
     */
    boolean delete(List<Long> idList);
}
