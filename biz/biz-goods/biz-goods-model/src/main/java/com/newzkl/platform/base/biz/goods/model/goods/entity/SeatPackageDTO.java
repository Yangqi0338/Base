package com.newzkl.platform.base.biz.goods.model.goods.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 席位套餐领域对象
 *
 * <p>虚拟商品的一种: 渠道商/供应商购买后转为商品位额度 (钱包 {@code GOODS_SEAT} 科目),
 * 不走 SPU 上下架与下单发货链路</p>
 */
@Data
public class SeatPackageDTO extends BaseDTO {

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
     * 状态
     */
    private CommonEnum.YesOrNo state;

}
