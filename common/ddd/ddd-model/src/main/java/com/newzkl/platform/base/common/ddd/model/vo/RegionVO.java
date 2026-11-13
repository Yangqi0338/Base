package com.newzkl.platform.base.common.ddd.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 地区运费规则
 *
 * @author KC
 */
@Data
public class RegionVO extends BaseInfo implements Serializable {

    /**
     * 省份编码列表
     */
    private List<Integer> province;

    /**
     * 城市编码列表
     */
    private List<Integer> city;

    /**
     * 区县编码列表
     */
    private List<Integer> region;

    /**
     * 类型 1:指定地区 2:不配送
     */
    private ExpressEnum.RegionType type;

    /**
     * 首件/首重/首体积
     */
    private BigDecimal firstPiece;

    /**
     * 首费
     */
    private Money firstAmount;

    /**
     * 续件/续重/续体积
     */
    private BigDecimal secondPiece;

    /**
     * 续费
     */
    private Money secondAmount;
}
