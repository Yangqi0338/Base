package com.newzkl.platform.base.biz.market.model.dto.cci;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分销活动商品快照
 *
 * <p>以 JSON 串存于 {@code cci_activity_goods.goods_snapshot_json}, 选品落库时取当刻商品信息固化,
 * 活动期内商品改名/调价不影响活动展示与追溯</p>
 *
 * @author noah
 */
@Data
public class CciGoodsSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 主图地址
     */
    private String mainImg;

    /**
     * 销售价
     */
    private Money salePrice;
}
