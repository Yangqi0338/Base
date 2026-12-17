package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.biz.store.model.vo.CciAwardVO;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * CCI 活动奖励出站端口
 *
 * <p>跨域取活动商品展示奖励金额, 经 biz-market facade 实现</p>
 *
 * @author noah
 */
public interface CciAwardApi {

    /**
     * 查活动商品展示奖励金额
     *
     * @param activityId 活动ID
     * @param spuId 商品 SPU ID
     * @param sellPrice 商品销售价 (展示基数)
     * @return 奖励金额, 不可展示时 usable=false 且金额为空
     */
    CciAwardVO cciAward(Long activityId, Long spuId, Money sellPrice);
}
