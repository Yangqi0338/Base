package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.IndustryDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.IndustryPageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.IndustryVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 行业
 *
 * @author fang
 */
@Mapper
@Repository
public interface IndustryDAO extends BaseMapper<IndustryDO> {

    /**
     * 构建行业通用查询条件
     *
     * @param industryQuery 查询参数
     * @return 查询条件，恒非 null
     */
    default BaseLambdaQueryWrapper<IndustryDO> getLw(IndustryPageQuery industryQuery) {
        BaseLambdaQueryWrapper<IndustryDO> wrapper = new BaseLambdaQueryWrapper<>(IndustryDO.class);
        wrapper.notNullEq(IndustryDO::getId, industryQuery.getId())
                .notEmptyIn(IndustryDO::getId, industryQuery.getIdList())
                .notEmptyLike(IndustryDO::getName, industryQuery.getName())
                .notEmptyLike(IndustryDO::getCategoryIdList, industryQuery.getCategoryId())
                .notNullNe(IndustryDO::getId, industryQuery.getNotIndustryId());
        // 不走 notEmptyNotIn: 该 helper 单元素时退化为 eq, 语义与 not in 相反
        wrapper.notIn(CollUtil.isNotEmpty(industryQuery.getNotIndustryIdList()),
                IndustryDO::getId, industryQuery.getNotIndustryIdList());
        wrapper.orderByDesc(IndustryDO::getId);
        return wrapper;
    }

}
