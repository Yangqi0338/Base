package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 微信公众号
 * @date 2024/4/810:40
 */
public interface StoreFacade {

    boolean openStore(StoreRegisterReq req);

    /**
     * 批量查询门店基础信息
     *
     * <p>对等旧 {@code IStoreFacade#batchQueryStoreInfo}, 供跨域富化门店名称/LOGO。</p>
     *
     * @param storeIdList 门店ID列表
     * @return 门店基础信息列表
     */
    List<StoreInfoRpcVO> batchQueryStoreInfo(List<Long> storeIdList);

    /**
     * 按渠道商查门店
     *
     * <p>对等旧 {@code IStoreFacade#storeByChannelId}, 供跨域判断渠道商是否已开店并取门店基础信息</p>
     *
     * @param channelId 渠道商ID
     * @return 门店基础信息, 无门店返回 null
     */
    StoreInfoRpcVO storeByChannelId(Long channelId);

    /** 按门店ID查询基础信息，无门店返回 null。 */
    StoreInfoRpcVO storeById(Long storeId);

    /** 获取账号的默认门店ID。 */
    Long defaultStoreId(Long accountId);

    /** 更新门店已发布样式编码。 */
    void updateStyleCode(Long storeId, String styleCode);

}
