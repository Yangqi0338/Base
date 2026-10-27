package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.pay.res.StoreOrderInfo;

/**
 * 门店域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface StoreApi {

    /**
     * 按开店信息开通门店
     *
     * @param accountId 渠道商账号ID
     * @param storeInfo 开店信息 (门店名称、类型、地址、负责人、联系方式)
     * @return 是否成功
     */
    boolean openStore(Long accountId, StoreOrderInfo storeInfo);
}
