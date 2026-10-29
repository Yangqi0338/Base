package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.finance.model.pay.vo.OrderPayeeInfoVO;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.RawJsonStringTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付单
 * @author kc
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class PaymentDO extends BaseDO {
    /**
     * 交易单号
     */
    @Index
    private String tradeNo;

    /**
     * 订单号
     */
    @Index
    private String orderNo;

    /**
     * 客户id
     */
    @Index
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 下单账号身份 (回调侧据此区分渠道商/脉脉通渠道商动账)
     */
    private AccountEnum.Identity identity;

    /**
     * 支付金额
     */
    private Money payAmount;

    /**
     * 商品金额
     */
    private Money goodsAmount;

    /**
     * 消费类型
     */
    @Index
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;

    /**
     * 支付凭证
     */
    @JsonSerializable(typeHandler = RawJsonStringTypeHandler.class)
    private String payInfo;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 三方交易单号
     */
    private String tripartiteTradeNo;

    /**
     * 订单信息
     */
    @JsonSerializable(typeHandler = RawJsonStringTypeHandler.class)
    private String orderInfo;

    /**
     * 收款方信息
     * @ext 金额(分)
     */
    @JsonSerializable
    private List<OrderPayeeInfoVO> payeeInfo;

    /**
     * 支付时间
     */
    @Index
    private LocalDateTime payTime;

    /**
     * 支付单取消时间
     *
     * <p>落库时按「创建时间 + 配置 TTL」预写, 是预定取消时刻而非实际关闭时刻;
     * 超时任务按此列筛选关闭, 支付凭证有效期亦以此列为界</p>
     */
    @Index
    private LocalDateTime cancelTime;

}
