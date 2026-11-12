package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseCollectDO;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 学习内容收藏 DAO
 *
 * @author noah
 */
@Mapper
public interface CourseCollectDAO extends BaseMapper<CourseCollectDO> {

    /**
     * 构建分页查询条件
     *
     * @param query 查询条件
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CourseCollectDO> getLw(LearningCollectQuery query) {
        BaseLambdaQueryWrapper<CourseCollectDO> wrapper = new BaseLambdaQueryWrapper<CourseCollectDO>()
                .notNullEq(CourseCollectDO::getUserId, query.getAccountId())
                .notNullEq(CourseCollectDO::getIdentity, query.getIdentity());
        wrapper.orderByDesc(CourseCollectDO::getCreateTime);
        return wrapper;
    }

    /**
     * 查用户对内容的收藏行主键, 只取已删除行
     *
     * <p>绕过逻辑删除过滤, 供取消收藏后再收藏复用原行</p>
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID
     * @return 已删除行主键, 不存在返回 null
     */
    @Select("SELECT id FROM course_collect WHERE user_id = #{userId} AND course_id = #{courseId} "
            + "AND del_flag IS NULL ORDER BY id DESC LIMIT 1")
    Long selectDeletedId(@Param("userId") Long userId, @Param("courseId") Long courseId);
}
