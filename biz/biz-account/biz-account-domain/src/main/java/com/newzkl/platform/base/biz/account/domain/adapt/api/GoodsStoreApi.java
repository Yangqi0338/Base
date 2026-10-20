package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 商品域门店出站端口 (outbound port)
 *
 * <p>跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
 *
 * @author KC
 */
public interface GoodsStoreApi {

    /**
     * 建立门店与账号的关联
     *
     * @param req 关联入参
     */
    void createStoreAccount(StoreAccountCreateReq req);
}
