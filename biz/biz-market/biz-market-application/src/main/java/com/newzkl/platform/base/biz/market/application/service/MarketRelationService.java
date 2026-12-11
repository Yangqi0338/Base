package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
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
     * 将渠道商绑定到供应商当前关联的全部市场
     *
     * @param channelId 渠道商账号ID
     * @param supplierId 供应商账号ID
     */
    void bindChannelToSupplierMarkets(Long channelId, Long supplierId);

    /**
     * 创建租户专属市场并绑定渠道平台账号
     *
     * @param market    市场数据
     * @param channelId 渠道平台账号 ID
     * @return 市场 ID
     */
    Long createExclusiveMarket(MarketDTO market, Long channelId);

    /**
     * 将 SPU 发布到租户专属市场
     *
     * @param channelId 租户渠道账号 ID
     * @param spuId     SPU ID
     */
    void publishSpuToExclusiveMarket(Long channelId, Long spuId);
}
