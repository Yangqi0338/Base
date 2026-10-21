package com.newzkl.platform.base.common.ddd.facade;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单配置 VO
 *
 * <p>本地化自旧 {@code com.zkl.scm.rpc.order.OrderConfigVO}, 以 JSON 串存于字典
 * {@code DictEnum.Key.ORDER_CONFIG} (字典码 1002)。</p>
 *
 * <p>充值单笔上下限复用本配置的 {@code rechargeMinAmount}/{@code rechargeMaxAmount} 两键
 * (单位元, 含边界), 旧字典没有这两个键时按默认 1 / 100000 元处理, 见
 * {@link #rechargeMinAmountOrDefault()} / {@link #rechargeMaxAmountOrDefault()}。</p>
 *
 * @author KC
 */
@Data
public class OrderConfigVO implements Serializable {

    /**
     * 单笔充值最低金额默认值 (元)
     */
    public static final BigDecimal DEFAULT_RECHARGE_MIN_AMOUNT = new BigDecimal("1");

    /**
     * 单笔充值最高金额默认值 (元)
     */
    public static final BigDecimal DEFAULT_RECHARGE_MAX_AMOUNT = new BigDecimal("100000");

    /**
     * 订单发货后自动收货天数
     */
    @NotNull(message = "autoReceive?")
    private Integer autoReceive;

    /**
     * 订单收货后无法售后天数
     */
    @NotNull(message = "notRefund?")
    private Integer notRefund;

    /**
     * 申请售后后自动同意天数
     */
    @NotNull(message = "autoAgreeRefund?")
    private Integer autoAgreeRefund;

    /**
     * 虚拟销量最小值
     */
    @NotNull(message = "virtualSalesVolumeMin?")
    private Integer virtualSalesVolumeMin;

    /**
     * 虚拟销量最大值
     */
    @NotNull(message = "virtualSalesVolumeMax?")
    private Integer virtualSalesVolumeMax;

    /**
     * 单笔充值最低金额 (元, 含边界)
     *
     * <p>不设 {@code @NotNull}: 旧字典行没有该键, 反序列化为 null 时由调用方回退默认值。
     * 渠道商充值 ({@code RECHARGE}) 与供应商运营账户充值 ({@code SUPPLIER_RECHARGE}) 共用。</p>
     */
    private BigDecimal rechargeMinAmount;

    /**
     * 单笔充值最高金额 (元, 含边界)
     *
     * <p>不设 {@code @NotNull}: 旧字典行没有该键, 反序列化为 null 时由调用方回退默认值。</p>
     */
    private BigDecimal rechargeMaxAmount;

    /**
     * 取生效的单笔充值最低金额 (元)
     *
     * @return 配置值; 未配置时为默认 1 元
     */
    public BigDecimal rechargeMinAmountOrDefault() {
        return rechargeMinAmount == null ? DEFAULT_RECHARGE_MIN_AMOUNT : rechargeMinAmount;
    }

    /**
     * 取生效的单笔充值最高金额 (元)
     *
     * @return 配置值; 未配置时为默认 100000 元
     */
    public BigDecimal rechargeMaxAmountOrDefault() {
        return rechargeMaxAmount == null ? DEFAULT_RECHARGE_MAX_AMOUNT : rechargeMaxAmount;
    }
}
