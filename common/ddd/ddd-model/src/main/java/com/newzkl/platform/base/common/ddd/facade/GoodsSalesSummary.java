package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品销售汇总(按某一维度聚合的销量与销售额)
 *
 * <p>跨域取数用: 维度由调用方语义决定(如市场), 销售额口径为 C 端用户付款金额</p>
 */
@Data
public class GoodsSalesSummary implements Serializable {

    /** 销量(件) */
    private Integer salesCount;

    /** 销售额
     * @ext 累计值(C 端用户付款金额口径)
     */
    private Money salesAmount;
}