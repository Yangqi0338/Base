package com.newzkl.platform.base.biz.market.model.req.cci;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * CCI 分销活动移除商品入参
 *
 * @author noah
 */
@Data
public class CciActivityGoodsRemoveReq {

    /**
     * 活动ID
     */
    @NotNull
    private Long activityId;

    /**
     * 活动商品行 ID 集
     */
    @NotEmpty
    private List<Long> goodsRowIds;
}
