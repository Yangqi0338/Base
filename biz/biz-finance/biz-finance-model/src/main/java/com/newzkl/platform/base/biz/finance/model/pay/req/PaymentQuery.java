package com.newzkl.platform.base.biz.finance.model.pay.req;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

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

    /**
     * 身份
     */
    private AccountEnum.Identity identity;

    /**
     * 交易单号
     */
    private List<String> orderNoList;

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
     * 是否按主键倒序
     *
     * <p>true 时 {@code getLw} 末尾追加 id 降序, 用于替代原
     * {@code getLwOrderByIdDesc} / {@code getLwByOrderNo} 的固定排序; null 时不追加排序, 与原 {@code getLw} 一致。
     * 不参与接口入参绑定。</p>
     */
    @JsonIgnore
    private Boolean orderByIdDesc;

    /**
     * 设置单个交易单号
     *
     * <p>写入 {@link #tradeNoList}, 由 DAO 的 {@code notEmptyIn} 生成条件; 单元素时退化为等值匹配。
     * 仅供内部构造查询条件, 不参与接口入参绑定。</p>
     *
     * @param tradeNo 交易单号
     */
    @JsonIgnore
    public void setTradeNo(String tradeNo) {
        this.tradeNoList = doWrapperList(this.tradeNoList, tradeNo);
    }

    public void setOrderNo(String orderNo) {
        this.orderNoList = doWrapperList(this.orderNoList, orderNo);
    }
}