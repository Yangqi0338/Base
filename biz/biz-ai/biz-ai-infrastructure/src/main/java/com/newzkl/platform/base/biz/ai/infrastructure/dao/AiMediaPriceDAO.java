package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 媒体价格数据库访问接口
 */
@Mapper
public interface AiMediaPriceDAO extends BaseMapper<AiMediaPriceDO> {

    /**
     * 构建媒体价格查询条件
     *
     * <p>由原 {@code getLwByPriceCode(String)} 并入: 档位编码以枚举名落库,
     * 调用方构造 {@link AiMediaPriceQuery} 后调用本方法。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiMediaPriceDO> getLw(AiMediaPriceQuery query) {
        BaseLambdaQueryWrapper<AiMediaPriceDO> wrapper = new BaseLambdaQueryWrapper<>(AiMediaPriceDO.class);
        wrapper.eq(AiMediaPriceDO::getPriceCode, query.getPriceCode());
        return wrapper;
    }
}
