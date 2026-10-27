package com.newzkl.platform.base.biz.finance.model.support;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 席位套餐跨域投影 (finance 本地)
 *
 * @author KC
 */
@Data
public class SeatPackageApiVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 席位套餐名称
     */
    private String seatPackageName;

    /**
     * 商品个数
     */
    private Integer seatNum;

    /**
     * 套餐价格
     */
    private Money packagePrice;
}
