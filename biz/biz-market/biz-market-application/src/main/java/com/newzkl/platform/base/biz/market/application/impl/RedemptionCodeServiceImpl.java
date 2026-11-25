package com.newzkl.platform.base.biz.market.application.impl;

import com.newzkl.platform.base.biz.market.application.RedemptionCodeService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.market.domain.market.RedemptionCodeDomain;
import com.newzkl.platform.base.biz.market.domain.market.support.RedemptionCodeRedeemLimiter;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementActivateDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeRedeemDTO;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRedeemRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 兑换码核销编排实现
 *
 * <p>领域层完成校验与券码状态流转, 这里按核销结果调用账号权益激活, 两者同一事务</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedemptionCodeServiceImpl implements RedemptionCodeService {

    private final RedemptionCodeDomain redemptionCodeDomain;

    private final AccountEntitlementApi accountEntitlementApi;

    private final RedemptionCodeRedeemLimiter redemptionCodeRedeemLimiter;

    @Override
    @DistributedLock(key = "'redemption:account:' + #accountId")
    @Transactional(rollbackFor = Exception.class)
    public RedemptionCodeRedeemRes redeem(String code, Long accountId, String phone,
                                          AccountEnum.Identity identity) {
        redemptionCodeRedeemLimiter.checkNotFrozen(accountId);
        RedemptionCodeRedeemDTO result;
        try {
            result = redemptionCodeDomain.redeem(code, accountId, phone, identity);
        } catch (BusinessException e) {
            if (e.equalsCode(RedemptionCodeErrorCode.CODE_NOT_FOUND)) {
                redemptionCodeRedeemLimiter.recordFailure(accountId);
            }
            throw e;
        }
        if (result.isActivate()) {
            AccountEntitlementActivateDTO activate = new AccountEntitlementActivateDTO();
            activate.setAccountId(result.getAccountId());
            activate.setClient(result.getClient());
            activate.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
            activate.setEntitlementName(result.getPackageName());
            activate.setLevelId(result.getLevelId());
            activate.setPackageId(result.getPackageId());
            activate.setValidityHours(result.getValidityHours());
            AccountEntitlementDTO entitlement = accountEntitlementApi.activate(activate);
            result.setEntitlementEndTime(entitlement == null ? null : entitlement.getEndTime());
            log.info("[market][redemption] 券码核销完成 batchId={} accountId={} packageId={}",
                    result.getBatchId(), accountId, result.getPackageId());
        }
        redemptionCodeRedeemLimiter.clear(accountId);
        return TransferUtils.transfer(result, RedemptionCodeRedeemRes::new);
    }
}
