package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseAccountRelationDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程-用户拥有关系 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseAccountRelationDAO extends BaseMapper<CourseAccountRelationDO> {
}
