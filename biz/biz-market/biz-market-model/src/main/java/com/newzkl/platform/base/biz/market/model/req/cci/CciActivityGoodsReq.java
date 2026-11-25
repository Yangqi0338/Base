package com.newzkl.platform.base.biz.market.model.req.cci;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * CCI 分销活动追加商品入参
 *
 * @author noah
 */
@Data
public class CciActivityGoodsReq {

    /**
     * 活动ID
     */
    @NotNull
    private Long activityId;

    /**
     * 追加商品集
     */
    @NotEmpty
    @Valid
    private List<CciActivitySaveReq.GoodsItem> goods;
}
