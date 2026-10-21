package com.newzkl.platform.base.common.ddd.facade;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.annotation.JSONField;
import com.newzkl.platform.base.common.core.model.money.Money;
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
 * <p>充值单笔上下限复用本配置的 {@code rechargeMinAmount}/{@code rechargeMaxAmount} 两键,
 * <b>字典 JSON 中单位为分</b> (如 100 = 1 元, 10000000 = 100000 元), 字段类型为 {@link Money};
 * 旧字典没有这两个键时按默认 1 元 / 100000 元 (100 / 10000000 分) 处理, 见
 * {@link #rechargeMinAmountOrDefault()} / {@link #rechargeMaxAmountOrDefault()}。</p>
 *
 * <p>两个 Money 字段标了 fastjson2 {@code @JSONField(serialize=false, deserialize=false)}:
 * 订单域用 fastjson2 解析整份字典 JSON, 而 fastjson2 对「标量 → Money」不支持 (会抛
 * {@code JSONException}), 故该域忽略这两键 (业务不消费); 财务域
 * {@code DictApiImpl#queryOrderConfig} 按分自行解析。Jackson 出参不受该注解影响。</p>
 *
 * @author KC
 */
@Data
public class OrderConfigVO implements Serializable {

    /**
     * 单笔充值最低金额默认值: 100 分 = 1 元
     */
    public static final Money DEFAULT_RECHARGE_MIN_AMOUNT = Money.of(100L);

    /**
     * 单笔充值最高金额默认值: 10000000 分 = 100000 元
     */
    public static final Money DEFAULT_RECHARGE_MAX_AMOUNT = Money.of(10_000_000L);

    /**
     * 订单发货后自动收货天数
     */
    @NotNull(message = "autoReceive?")
    private Integer autoReceive;

    /**
     * 订单收货后自动完成天数
     *
     * @ext 可空(旧字典无此键), 未配置时回退 notRefund, 再缺省 7 天
     */
    private Integer autoComplete;

    /**
     * 订单收货后无法售后天数
     *
     * @ext 旧口径保留兼容, autoComplete/autoCloseRefund 缺省时回退此值
     */
    @NotNull(message = "notRefund?")
    private Integer notRefund;

    /**
     * 申请售后后自动同意天数
     */
    @NotNull(message = "autoAgreeRefund?")
    private Integer autoAgreeRefund;

    /**
     * 售后待填物流或已拒绝后超时自动关闭天数
     *
     * @ext 可空(旧字典无此键), 未配置时回退 notRefund, 再缺省 7 天
     */
    private Integer autoCloseRefund;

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
     * 单笔充值最低金额 (字典单位: 分; 含边界)
     *
     * <p>不设 {@code @NotNull}: 旧字典行没有该键, 反序列化为 null 时由调用方回退默认值。
     * 渠道商充值 ({@code RECHARGE}) 与供应商运营账户充值 ({@code SUPPLIER_RECHARGE}) 共用。</p>
     */
    @JSONField(serialize = false, deserialize = false)
    private Money rechargeMinAmount;

    /**
     * 单笔充值最高金额 (字典单位: 分; 含边界)
     *
     * <p>不设 {@code @NotNull}: 旧字典行没有该键, 反序列化为 null 时由调用方回退默认值。</p>
     */
    @JSONField(serialize = false, deserialize = false)
    private Money rechargeMaxAmount;

    /**
     * 取生效的单笔充值最低金额
     *
     * @return 配置值 (Money, 分); 未配置或为空语义时为默认 100 分 (1 元)
     */
    public Money rechargeMinAmountOrDefault() {
        return Money.isNull(rechargeMinAmount) ? DEFAULT_RECHARGE_MIN_AMOUNT : rechargeMinAmount;
    }

    /**
     * 取生效的单笔充值最高金额
     *
     * @return 配置值 (Money, 分); 未配置或为空语义时为默认 10000000 分 (100000 元)
     */
    public Money rechargeMaxAmountOrDefault() {
        return Money.isNull(rechargeMaxAmount) ? DEFAULT_RECHARGE_MAX_AMOUNT : rechargeMaxAmount;
    }

    /**
     * 字典原始值转 Money (充值上下限统一口径: <b>分</b>)
     *
     * <p>字典 JSON 中 {@code rechargeMinAmount}/{@code rechargeMaxAmount} 存的是<b>分</b>
     * (100 = 1 元)。反序列化禁止走"数字按元"的默认转换, 各读写方 (finance {@code DictApiImpl}
     * 与管理端配置页 {@code ConfigController}) 统一调用本方法, 避免同一份字典被按元解释而放大 100 倍。</p>
     *
     * <p>兼容规则: JSON 数字按分; 字符串含小数点按元 (兼容旧 Money 序列化产物, 如 {@code "1.00"}),
     * 纯整数按分; 非法值返回 null 交默认值兜底。</p>
     *
     * @param raw 字典原始值 (Number/String/null)
     * @return Money (分), 无法解析时 null
     */
    public static Money dictValueToMoney(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            if (raw instanceof Number number) {
                return Money.of(new BigDecimal(number.toString()).longValue());
            }
            String text = StrUtil.trimToNull(raw.toString());
            if (text == null) {
                return null;
            }
            BigDecimal amount = new BigDecimal(text);
            return text.contains(".") ? Money.of(amount) : Money.of(amount.longValue());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Money 转字典分值 (写回字典时使用)
     *
     * @param money 金额 (Money, 分), 可为 null
     * @return 分值 long, null/空语义返回 null
     */
    public static Long moneyToDictCent(Money money) {
        return Money.isNull(money) ? null : money.getCent();
    }
}
