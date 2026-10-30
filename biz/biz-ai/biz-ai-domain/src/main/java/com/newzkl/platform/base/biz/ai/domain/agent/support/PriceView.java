package com.newzkl.platform.base.biz.ai.domain.agent.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品价格口径（决定价格过滤字段与卡片价格标签）
 *
 * <p>不同身份的 Agent 可见价格不同：面向消费者只能用销售价口径，
 * 面向渠道商才是供货价口径，两者不得混用或同时下发
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceView {

    /**
     * 价格区间下限字段名
     * @ext 检索元数据
     */
    private String minField;

    /**
     * 价格区间上限字段名
     * @ext 检索元数据
     */
    private String maxField;

    /**
     * 卡片价格标签
     * @ext 面向用户的业务名称
     */
    private String cardLabel;

    /**
     * 销售价口径（面向消费者）
     */
    private static final PriceView SALE = new PriceView("salePriceMinCent", "salePriceMaxCent", "售价");

    /**
     * 供货价口径（面向渠道商，禁止下发给消费者）
     */
    private static final PriceView SUPPLY = new PriceView("supplyPriceMinCent", "supplyPriceMaxCent", "供货价");

    /**
     * 销售价口径
     *
     * @return 面向消费者的价格口径
     */
    public static PriceView sale() {
        return SALE;
    }

    /**
     * 供货价口径
     *
     * @return 面向渠道商的价格口径
     */
    public static PriceView supply() {
        return SUPPLY;
    }
}
