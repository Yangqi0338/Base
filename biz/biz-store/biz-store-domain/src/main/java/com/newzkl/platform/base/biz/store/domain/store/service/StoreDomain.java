package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.money.Money;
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

    /**
     * 查询渠道商名下门店列表
     *
     * <p>按归属渠道商过滤, 供跨域解析门店上下文(门店级统计的单店默认/多店必传校验)</p>
     *
     * @param channelId 渠道商账号ID
     * @return 门店列表, 无门店返回空列表
     */
    List<StoreDTO> storeListByChannel(Long channelId);

    /**
     * 查询平台门店总数
     *
     * <p>当前值直查, 供数字门店开通数展示</p>
     *
     * @return 门店总数
     */
    long storeCount();

    Page<StoreSearchRes> storeSearchPage(StoreQuery query);



    /**
     * 按支付成功订单商品行累加门店累计总销量
     *
     * <p>按门店汇总商品数量, 只增不减; 退款不处理</p>
     *
     * @param skuOrderList 订单商品行
     */
    void increaseTotalSellNum(List<SkuOrderMessageVO> skuOrderList);

    /**
     * 累加门店累计支付订单数与营业额
     *
     * @param storeId   门店ID
     * @param payAmount 本次支付单实付金额
     */
    void increasePayStats(Long storeId, Money payAmount);
}
