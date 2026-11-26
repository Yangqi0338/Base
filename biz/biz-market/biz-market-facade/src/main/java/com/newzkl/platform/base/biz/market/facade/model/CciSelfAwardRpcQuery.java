package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 活动商品展示奖励查询入参
 *
 * <p>商品详情等单商品展示场景按第一代 (下单人自返) 奖励配置取 CCI 与佣金角标金额</p>
 *
 * @author noah
 */
@Data
public class CciSelfAwardRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动ID
     */
    @NotNull
    private Long activityId;

    /**
     * 商品 SPU ID
     * @ext 用于校验商品是否在活动有效商品集内, 不在则视为不可展示
     */
    @NotNull
    private Long spuId;

    /**
     * 商品销售价 (展示基数)
     */
    private Money sellPrice;
}
