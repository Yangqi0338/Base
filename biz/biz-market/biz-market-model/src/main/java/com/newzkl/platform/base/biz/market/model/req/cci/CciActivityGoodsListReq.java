package com.newzkl.platform.base.biz.market.model.req.cci;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * C 端活动商品按 ID 集查询入参
 *
 * <p>活动专区商品卡批量取数, 只按活动商品行 ID 定位</p>
 *
 * @author noah
 */
@Data
public class CciActivityGoodsListReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动商品行 ID 集合
     */
    @NotEmpty(message = "活动商品ID集合不能为空")
    private List<Long> goodsIds;
}
