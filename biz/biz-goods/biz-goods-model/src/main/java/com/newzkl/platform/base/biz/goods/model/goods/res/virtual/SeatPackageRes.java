package com.newzkl.platform.base.biz.goods.model.goods.res.virtual;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 席位套餐出参
 */
@Data
public class SeatPackageRes extends BaseRes {

    /**
     * 席位套餐code
     */
    private String seatPackageCode;

    /**
     * 席位套餐名称
     */
    private String seatPackageName;

    /**
     * 席位个数
     */
    private Integer seatNum;

    /**
     * 套餐价格
     */
    private Money packagePrice;

    /**
     * 描述
     */
    private String packageDescribe;

    /**
     * 状态：0 禁用,1 启用
     */
    private CommonEnum.YesOrNo state;

}
