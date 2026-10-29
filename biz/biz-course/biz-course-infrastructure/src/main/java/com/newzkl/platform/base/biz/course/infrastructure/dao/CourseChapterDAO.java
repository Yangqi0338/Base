package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseChapterDO;
import com.newzkl.platform.base.biz.course.model.chapter.query.CourseChapterQuery;
import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterStatRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 课程章节 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseChapterDAO extends BaseMapper<CourseChapterDO> {

    /**
     * 构建课程章节查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤: 分页列表、
     * 课程下章节列表 (courseId)、章节序号唯一性校验 (courseId + chapterNum + notId)
     * 均复用本方法。排序恒为课程主键升序、章节数升序, 单课程查询时等价于章节数升序。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<CourseChapterDO> getLw(CourseChapterQuery query) {
        BaseLambdaQueryWrapper<CourseChapterDO> wrapper = new BaseLambdaQueryWrapper<CourseChapterDO>()
                .notEmptyIn(CourseChapterDO::getId, query.getIdList())
                .notNullEq(CourseChapterDO::getCourseId, query.getCourseId())
                .notEmptyLike(CourseChapterDO::getTitle, query.getTitle())
                .notNullEq(CourseChapterDO::getChapterNum, query.getChapterNum())
                .notNullNe(CourseChapterDO::getId, query.getNotId())
                .notNullEq(CourseChapterDO::getIsFree, query.getIsFree())
                .notNullEq(CourseChapterDO::getIsEnabled, query.getIsEnabled())
                .between(CourseChapterDO::getCreateTime, query.getCreateTime());
        wrapper.orderByAsc(CourseChapterDO::getCourseId).orderByAsc(CourseChapterDO::getChapterNum);
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 批量统计课程有效章节数与总时长
     *
     * <p>只统计启用({@code is_enabled = 1})且未删除({@code del_flag = 0})的章节。
     * {@code totalDurationSeconds} 由仓储实现按百分秒换算填充, 此处只返回主键/章节数/总百分秒。</p>
     *
     * @param courseIdList 课程主键列表, 调用方保证非空
     * @return 统计列表
     */
    @Select("<script>"
            + "SELECT course_id AS courseId, COUNT(*) AS chapterCount, "
            + "IFNULL(SUM(duration_centisecond), 0) AS totalDurationCentisecond "
            + "FROM course_chapter "
            + "WHERE del_flag = 0 AND is_enabled = 1 "
            + "AND course_id IN "
            + "<foreach collection='courseIdList' item='cid' open='(' separator=',' close=')'>#{cid}</foreach> "
            + "GROUP BY course_id"
            + "</script>")
    List<CourseChapterStatRes> batchStat(@Param("courseIdList") List<Long> courseIdList);
}
