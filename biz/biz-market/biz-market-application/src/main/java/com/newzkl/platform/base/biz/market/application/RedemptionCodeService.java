package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRedeemRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 兑换码核销编排服务
 */
public interface RedemptionCodeService {

    /**
     * 核销券码并激活账号权益
     *
     * @param code      券码
     * @param accountId 当前账号ID
     * @param phone     当前手机号
     * @param identity  当前身份
     * @return 核销结果
     */
    RedemptionCodeRedeemRes redeem(String code, Long accountId, String phone, AccountEnum.Identity identity);
}
