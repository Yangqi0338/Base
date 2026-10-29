package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseDO;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseDAO extends BaseMapper<CourseDO> {

    /**
     * 构建课程查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤: 分页列表、
     * 按编码取单条 (courseNo)、按主键更新 (idList)、按分类与启用状态取列表
     * (categoryId + isEnabled)、讲师跨表回滤 (lecturerIds) 均复用本方法。
     * 排序恒为主键倒序。</p>
     *
     * <p>{@code lecturerIds} 为讲师跨表条件解析结果: {@code null} 不过滤;
     * 空集合表示无命中讲师, 以主键 {@code -1} 生成恒空条件; 非空集合按
     * {@code lecturer_id in (...)} 过滤。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<CourseDO> getLw(CourseQuery query) {
        BaseLambdaQueryWrapper<CourseDO> wrapper = new BaseLambdaQueryWrapper<CourseDO>()
                .notEmptyIn(CourseDO::getId, query.getIdList())
                .notEmptyEq(CourseDO::getCourseNo, query.getCourseNo())
                .notEmptyLike(CourseDO::getTitle, query.getTitle())
                .notNullEq(CourseDO::getCategoryId, query.getCategoryId())
                .notNullEq(CourseDO::getLecturerId, query.getLecturerId())
                .notNullEq(CourseDO::getIsEnabled, query.getIsEnabled())
                .between(CourseDO::getCreateTime, query.getCreateTime());
        if (query.getLecturerIds() != null) {
            if (query.getLecturerIds().isEmpty()) {
                wrapper.eq(CourseDO::getId, -1L);
            } else {
                wrapper.in(CourseDO::getLecturerId, query.getLecturerIds());
            }
        }
        wrapper.orderByDesc(CourseDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
