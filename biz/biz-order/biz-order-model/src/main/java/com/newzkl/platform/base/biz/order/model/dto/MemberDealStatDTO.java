package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 会员累计成交统计
 */
@Data
public class MemberDealStatDTO {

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
