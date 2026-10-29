package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseAccountRelationDO;
import com.newzkl.platform.base.biz.course.model.course.query.CourseAccountRelationQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程-用户拥有关系 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseAccountRelationDAO extends BaseMapper<CourseAccountRelationDO> {

    /**
     * 构建课程-用户拥有关系查询条件
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<CourseAccountRelationDO> getLw(CourseAccountRelationQuery query) {
        BaseLambdaQueryWrapper<CourseAccountRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CourseAccountRelationDO.class);
        wrapper.notNullEq(CourseAccountRelationDO::getCourseId, query.getCourseId())
                .notNullEq(CourseAccountRelationDO::getAccountId, query.getAccountId())
                .notNullEq(CourseAccountRelationDO::getIdentity, query.getIdentity())
                .notEmptyIn(CourseAccountRelationDO::getCourseId, query.getCourseIds());
        wrapper.orderBy(query);
        return wrapper;
    }
}
