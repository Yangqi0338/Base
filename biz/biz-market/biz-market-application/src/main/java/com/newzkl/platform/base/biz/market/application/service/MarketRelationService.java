package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRelationVO;

/**
 * 市场关联关系应用服务
 *
 * @author KC
 */
public interface MarketRelationService {

    /**
     * 分页查询市场与用户的关联关系
     *
     * @param query 查询条件(市场ID + 绑定身份 + 渠道商ID集合 + 渠道商关键字 + 分页)
     * @return 关联关系分页; 已绑定行带绑定信息, 未绑定行 {@code bound=false}
     */
    Page<MarketRelationVO> queryMarketUserPage(MarketRelationQuery query);

    /**
     * 渠道商一次性继承供应商当前全部市场并设置市场选品范围
     *
     * @param channelId 渠道商账号ID
     * @param supplierId 供应商账号ID
     */
    void bindSupplierMarkets(Long channelId, Long supplierId);

}
