package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.model.req.market.MarketSupplierBindReq;

/**
 * 市场供应商关系应用服务
 */
public interface MarketSupplierRelationService {

    /**
     * 绑定市场唯一供应商
     *
     * @param req 绑定请求
     */
    void bind(MarketSupplierBindReq req);
}
