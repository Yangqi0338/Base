package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.pay.res.StoreOrderInfo;

/**
 * 账户域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IAccountFacade};
 * 中台化后跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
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
