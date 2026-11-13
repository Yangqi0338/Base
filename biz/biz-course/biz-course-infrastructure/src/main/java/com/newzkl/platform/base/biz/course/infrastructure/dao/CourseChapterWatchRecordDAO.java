package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseChapterWatchRecordDO;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentWatchRes;
import com.newzkl.platform.base.biz.course.model.watch.query.CourseChapterWatchRecordQuery;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseWatchStatisticRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 课程章节观看记录 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseChapterWatchRecordDAO extends BaseMapper<CourseChapterWatchRecordDO> {

    /**
     * 构建分页查询条件
     *
     * @param query 查询条件
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CourseChapterWatchRecordDO> getLw(CourseChapterWatchRecordQuery query) {
        BaseLambdaQueryWrapper<CourseChapterWatchRecordDO> wrapper = new BaseLambdaQueryWrapper<CourseChapterWatchRecordDO>()
                        .notEmptyIn(CourseChapterWatchRecordDO::getId, query.getIdList())
                        .notNullEq(CourseChapterWatchRecordDO::getUserId, query.getUserId())
                        .notNullEq(CourseChapterWatchRecordDO::getCourseId, query.getCourseId())
                        .notNullEq(CourseChapterWatchRecordDO::getCourseChapterId, query.getCourseChapterId())
                        .notNullEq(CourseChapterWatchRecordDO::getIsWatched, query.getIsWatched())
                        .between(CourseChapterWatchRecordDO::getCreateTime, query.getCreateTime());
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 累加观看次数并刷新观看时间
     *
     * @param id 记录主键
     * @return 受影响行数
     */
    @Update("UPDATE course_chapter_watch_record SET total_watch_times = IFNULL(total_watch_times, 0) + 1, "
            + "watch_time = NOW(), update_time = NOW() WHERE id = #{id} AND del_flag = 0")
    int addWatchTimes(@Param("id") Long id);

    /**
     * 累加观看时长并覆盖最新播放位置
     *
     * @param userId                       用户ID
     * @param courseChapterId              章节ID
     * @param watchDurationDeltaCentisecond 本次增量时长, 单位百分秒
     * @param lastWatchPositionCentisecond 最新播放位置, 单位百分秒
     * @return 受影响行数
     */
    @Update("UPDATE course_chapter_watch_record "
            + "SET watch_duration_centisecond = IFNULL(watch_duration_centisecond, 0) + #{delta}, "
            + "last_watch_position_centisecond = #{position}, "
            + "update_time = NOW() "
            + "WHERE user_id = #{userId} AND course_chapter_id = #{courseChapterId} AND del_flag = 0")
    int updateDuration(@Param("userId") Long userId,
                       @Param("courseChapterId") Long courseChapterId,
                       @Param("delta") int watchDurationDeltaCentisecond,
                       @Param("position") int lastWatchPositionCentisecond);

    /**
     * 批量统计用户在多个课程下的已观看章节数
     *
     * <p>只统计已观看({@code is_watched = 1})且未删除({@code del_flag = 0})的记录, 按课程分组计数。</p>
     *
     * @param userId       用户ID
     * @param courseIdList 课程ID列表, 调用方保证非空
     * @return 统计列表
     */
    @Select("<script>"
            + "SELECT user_id AS userId, course_id AS courseId, COUNT(*) AS watchedChapterCount "
            + "FROM course_chapter_watch_record "
            + "WHERE del_flag = 0 AND is_watched = 1 AND user_id = #{userId} "
            + "AND course_id IN "
            + "<foreach collection='courseIdList' item='cid' open='(' separator=',' close=')'>#{cid}</foreach> "
            + "GROUP BY user_id, course_id"
            + "</script>")
    List<CourseWatchStatisticRes> batchStatWatchedChapter(@Param("userId") Long userId,
                                                          @Param("courseIdList") List<Long> courseIdList);

    /**
     * 按内容聚合查用户最近观看的内容列表
     *
     * <p>按内容分组取最近一次观看时间倒序, join 课程表按身份口径过滤, 内容不存在或已删除的行不返回</p>
     *
     * @param userId   用户ID
     * @param identity 内容身份口径
     * @param limit    返回条数上限
     * @return 最近观看统计列表
     */
    @Select("SELECT wr.course_id AS courseId, MAX(wr.watch_time) AS watchTime "
            + "FROM course_chapter_watch_record wr "
            + "JOIN course c ON c.id = wr.course_id AND c.identity = #{identity} AND c.del_flag = 0 "
            + "WHERE wr.user_id = #{userId} AND wr.del_flag = 0 "
            + "GROUP BY wr.course_id "
            + "ORDER BY watchTime DESC "
            + "LIMIT #{limit}")
    List<LearningRecentWatchRes> listRecentByUserId(@Param("userId") Long userId,
                                                    @Param("identity") Long identity,
                                                    @Param("limit") Integer limit);
}
