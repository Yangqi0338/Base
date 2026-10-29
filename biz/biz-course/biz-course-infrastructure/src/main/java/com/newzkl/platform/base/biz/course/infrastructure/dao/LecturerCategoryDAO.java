package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.LecturerCategoryDO;
import com.newzkl.platform.base.biz.course.model.lecturercategory.query.LecturerCategoryQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 讲师分类 DAO
 *
 * @author KC
 */
@Mapper
public interface LecturerCategoryDAO extends BaseMapper<LecturerCategoryDO> {

    /**
     * 构建讲师分类查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤: 分页列表、
     * 全部启用分类 (isEnabled=1)、名称唯一性校验 (categoryNameEq + notId) 均复用本方法。
     * 排序恒为主键倒序。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<LecturerCategoryDO> getLw(LecturerCategoryQuery query) {
        BaseLambdaQueryWrapper<LecturerCategoryDO> wrapper = new BaseLambdaQueryWrapper<LecturerCategoryDO>()
                .notEmptyIn(LecturerCategoryDO::getId, query.getIdList())
                .notEmptyLike(LecturerCategoryDO::getCategoryName, query.getCategoryName())
                .notEmptyEq(LecturerCategoryDO::getCategoryName, query.getCategoryNameEq())
                .notNullNe(LecturerCategoryDO::getId, query.getNotId())
                .notNullEq(LecturerCategoryDO::getIsEnabled, query.getIsEnabled())
                .between(LecturerCategoryDO::getCreateTime, query.getCreateTime());
        wrapper.orderByDesc(LecturerCategoryDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
