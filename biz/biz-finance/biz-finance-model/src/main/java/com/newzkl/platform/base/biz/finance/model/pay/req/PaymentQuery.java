package com.newzkl.platform.base.biz.finance.model.pay.req;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 支付单
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PaymentQuery extends BizPageQuery {
    /**
     * 交易单号
     */
    private List<String> tradeNoList;
    public void setTradeNo(String tradeNo) {
        this.tradeNoList = doWrapperList(this.tradeNoList, tradeNo);
    }

    /**
     * 身份
     */
    private AccountEnum.Identity identity;

    /**
     * 交易单号
     */
    private List<String> orderNoList;
    public void setOrderNo(String orderNo) {
        this.orderNoList = doWrapperList(this.orderNoList, orderNo);
    }

    /**
     * 消费类型
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 客户id
     */
    @OauthUserId
    private Long accountId;

    /**
     * 充值档位
     */
    private Integer level;

    /**
     * 单个订单号精确匹配
     *
     * <p>仅 DAO 内部按订单号反查时赋值 (原 {@code getLwByOrderNo}); 不参与接口入参绑定。</p>
     */
    @JsonIgnore
    private String exactOrderNo;

    /**
     * 支付开始时间
     */
    private LocalDateTime payTimeStart;

    /**
     * 支付结束时间
     */
    private LocalDateTime payTimeEnd;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 排序项
         */
        DEFAULT(-1, "id", "DESC"),
        ;

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段
         */
        private final String field;

        /**
         * 排序方向
         */
        private final String mode;
    }
}