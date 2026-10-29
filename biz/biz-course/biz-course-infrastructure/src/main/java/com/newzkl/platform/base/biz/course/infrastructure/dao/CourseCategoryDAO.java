package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseCategoryDO;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程分类 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseCategoryDAO extends BaseMapper<CourseCategoryDO> {

    /**
     * 构建课程分类查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤: 分页列表、
     * 全部启用分类 (isEnabled=1)、名称唯一性校验 (categoryNameEq + notId) 均复用本方法。
     * 排序恒为排序值升序、主键倒序。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<CourseCategoryDO> getLw(CourseCategoryQuery query) {
        BaseLambdaQueryWrapper<CourseCategoryDO> wrapper = new BaseLambdaQueryWrapper<CourseCategoryDO>()
                .notEmptyIn(CourseCategoryDO::getId, query.getIdList())
                .notEmptyLike(CourseCategoryDO::getCategoryName, query.getCategoryName())
                .notEmptyEq(CourseCategoryDO::getCategoryName, query.getCategoryNameEq())
                .notNullNe(CourseCategoryDO::getId, query.getNotId())
                .notNullEq(CourseCategoryDO::getIsEnabled, query.getIsEnabled())
                .between(CourseCategoryDO::getCreateTime, query.getCreateTime());
        wrapper.orderByAsc(CourseCategoryDO::getSort).orderByDesc(CourseCategoryDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
