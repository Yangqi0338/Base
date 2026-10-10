package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 生图定价(营收 + 模型成本)
 *
 * <p>单张定价用本对象表示, 任务定价为其按出图张数倍乘的结果</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImagePrice {

    /**
     * 营收(向供应商收取)
     */
    private Money revenue;

    /**
     * 模型成本(付给供应商)
     */
    private Money modelCost;

    /**
     * 按张数倍乘
     *
     * @param count 张数
     * @return 倍乘后的定价
     */
    public AiImagePrice times(long count) {
        return new AiImagePrice(revenue.multiply(count), modelCost.multiply(count));
    }

    /**
     * 营收是否为正
     *
     * @return 营收大于 0 返回 true
     */
    public boolean positive() {
        return revenue != null && revenue.greaterThanZero();
    }
}