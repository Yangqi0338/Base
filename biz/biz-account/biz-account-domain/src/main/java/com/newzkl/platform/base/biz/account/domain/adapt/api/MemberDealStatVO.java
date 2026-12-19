package com.newzkl.platform.base.biz.account.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 会员累计成交统计
 */
@Data
public class MemberDealStatVO implements Serializable {

    /**
     * 累计成交笔数
     */
    private Integer countDealNumber;

    /**
     * 累计成交金额
     */
    private Money countDealAmount;
}
