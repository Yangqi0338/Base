package com.newzkl.platform.base.biz.goods.model.goods.res.virtual;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 席位套餐出参
 */
@Data
public class SeatPackageRes implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 主键
     */
    private Long id;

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
     * 套餐价格 (Money, 落库 BIGINT 分)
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

    /**
     * 状态：0 正常,1 已删除
     */
    private Integer deleted;

    /**
     * 创建人id
     */
    private Long createId;

    /**
     * 创建人名
     */
    private String createName;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

}
