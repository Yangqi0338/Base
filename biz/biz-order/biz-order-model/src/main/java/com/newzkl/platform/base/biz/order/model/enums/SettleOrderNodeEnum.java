package com.newzkl.platform.base.biz.order.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 结算订单节点
 *
 * <p>订单生命周期中会触发待结算订单落库/更新的节点; 每个节点先 upsert
 * {@code settle_order}(+item), 再按归属日期把金额追加到对应结算单。</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum SettleOrderNodeEnum {

    /**
     * 下单 (建单): 仅建待结算订单容器, 无金额明细
     */
    CREATE(0, "下单"),
    /**
     * 支付成功: 更新节点, 结算类型/归属日期以后续条件节点为准
     */
    PAID(1, "支付成功"),
    /**
     * 发货: 写运费明细 (运费归供应商, 发货垫付)
     */
    DELIVER(2, "发货"),
    /**
     * 收货: 写商品明细; RECEIVE 类型当天到期
     */
    RECEIVE(3, "收货"),
    /**
     * 完成: 写/补商品明细; ORDER_SUCCESS 当天到期, COMPLETE_DELAY 完成后 N 天到期
     */
    COMPLETE(4, "完成"),
    /**
     * 取消: 撤销未结算待结算订单
     */
    CANCEL(5, "取消"),
    /**
     * 售后: 未结算撤销 / 已结算生成次日反向待结算
     */
    REFUND(6, "售后"),
    ;

    /**
     * 节点编码
     */
    private final Integer code;
    /**
     * 节点名称
     */
    private final String value;

    /**
     * 按编码匹配
     *
     * @param code 节点编码
     * @return 匹配的枚举, 未匹配返回 null
     */
    public static SettleOrderNodeEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
