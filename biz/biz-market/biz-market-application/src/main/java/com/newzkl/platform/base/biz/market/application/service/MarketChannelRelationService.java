package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.query.market.MarketChannelRelationQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketChannelRelationVO;

/**
 * 市场-渠道商关联关系应用服务
 *
 * @author KC
 */
public interface MarketChannelRelationService {

    /**
     * 分页查询市场与渠道商的关联关系
     *
     * <p>分页骨架与总条数取自渠道商列表, 每行补该市场对该渠道商的绑定关系。</p>
     *
     * @param query 查询条件(市场ID + 绑定身份 + 渠道商ID集合 + 渠道商关键字 + 分页)
     * @return 关联关系分页; 已绑定行带绑定信息, 未绑定行 {@code bound=false}
     */
    Page<MarketChannelRelationVO> queryMarketChannelPage(MarketChannelRelationQuery query);

    /**
     * 渠道商一次性继承供应商当前全部市场并设置市场选品范围
     *
     * @param channelId 渠道商账号ID
     * @param supplierId 供应商账号ID
     */
    void bindSupplierMarkets(Long channelId, Long supplierId);

}
