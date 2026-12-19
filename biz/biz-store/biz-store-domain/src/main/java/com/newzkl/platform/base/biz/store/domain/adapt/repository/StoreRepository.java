package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;

/**
* 门店
* @author fang
*/
public interface StoreRepository {

    Long storeSave(StoreDTO storeDTO);
    int storeEdit(StoreDTO storeDTO);
    StoreDTO store(StoreQuery query);
    List<StoreDTO> storeList(StoreQuery query);
    Page<StoreDTO> storePage(StoreQuery storeQueryReq);

    /**
     * 查询平台门店总数
     *
     * <p>当前值直查, 供数字门店开通数展示</p>
     *
     * @return 门店总数
     */
    long storeCount();

    /**
     * 原子累加门店累计总销量
     *
     * <p>只增不减, 退款不处理; {@code delta <= 0} 不执行</p>
     *
     * @param storeId 门店ID
     * @param delta   本次累加数量
     */
    void increaseTotalSellNum(Long storeId, Long delta);

    /**
     * 原子累加门店累计支付订单数与营业额
     *
     * <p>每笔会员订单支付成功订单数加 1、营业额累加支付单实付；只增不减，退款不处理</p>
     *
     * @param storeId   门店ID
     * @param payAmount 本次支付单实付金额
     */
    void increasePayStats(Long storeId, Money payAmount);
}
