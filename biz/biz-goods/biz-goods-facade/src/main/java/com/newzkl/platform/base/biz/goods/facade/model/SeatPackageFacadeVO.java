package com.newzkl.platform.base.biz.goods.facade.model;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 席位套餐对外投影 (facade DTO)
 *
 * <p>供 biz-finance 渠道商/供应商购买席位时取套餐数量与价格, 避免调用方直连
 * biz-goods 内部 domain / model</p>
 *
 * @author KC
 */
@Data
public class SeatPackageFacadeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 席位套餐 code
     */
    private String seatPackageCode;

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
    private Long packagePrice;

    /**
     * 描述
     */
    private String packageDescribe;

    /**
     * 状态: 启用 / 禁用, 序列化为 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo state;
}
