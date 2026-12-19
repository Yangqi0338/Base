package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 会员累计成交统计出参
 */
@Data
public class MemberDealStatRpcVO implements Serializable {

    /**
     * 会员账号ID
     */
    private Long memberId;

    /**
     * 累计成交笔数
     */
    private Integer countDealNumber;

    /**
     * 累计成交金额
     */
    private Money countDealAmount;
}
