package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;

import java.util.List;

/**
* 门店
* @author fang
*/
public interface StoreDomain {

    Long storeSave(StoreReq storeReq);
    int storeEdit(StoreReq storeReq);
    StoreDTO store(Long storeId);

    Page<StoreRes> storePage(StoreQuery query);

    StoreDTO getStoreByChannelId(Long channelId);

    Page<StoreSearchRes> storeSearchPage(StoreQuery query);



    /**
     * 按支付成功订单商品行累加门店累计总销量
     *
     * <p>按门店汇总商品数量, 只增不减; 退款不处理</p>
     *
     * @param skuOrderList 订单商品行
     */
    void increaseTotalSellNum(List<SkuOrderMessageVO> skuOrderList);
}
