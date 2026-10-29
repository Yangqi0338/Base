package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketDO;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * MarketDAO继承基类
 */
@Mapper
@Repository
public interface MarketDAO extends BaseMapper<MarketDO> {

    /**
     * 构建市场查询条件
     *
     * <p>主键条件由 {@code MarketQuery#getIdList} 表达 (原 {@code getLwById} 的单主键=单元素集合),
     * 其余字段为空时不追加条件。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<MarketDO> getLw(MarketQuery query) {
        BaseLambdaQueryWrapper<MarketDO> wrapper = new BaseLambdaQueryWrapper<>(MarketDO.class)
                .notEmptyIn(MarketDO::getId, query.getIdList())
                .notEmptyIn(MarketDO::getCreatorId, query.getAccountIdList())
                .notEmptyLike(MarketDO::getMarketName, query.getMarketName())
                .notEmptyEq(MarketDO::getCategoryId, query.getCategoryId())
                .notEmptyEq(MarketDO::getMarketType, query.getMarketType())
                ;
        wrapper.orderBy(query);
        return wrapper;
    }

}