package com.newzkl.platform.base.biz.finance.application.purse.service.impl;


import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 采购金分配编排实现 (平台线下)
 *
 * @author niu
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PurseServiceImpl implements PurseService {

    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigDomain accountPurseConfigDomain;


    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlatformResult<Object> channelBalanceSync(AmountDistributionReq req) {
        Long accountId = req.getAccountId();
        Money amount = req.getAmount();
        try {
            // 增加收益账户余额
            AccountPurseAlterRecordReq channelRecordReq = buildAccountPurseAlterRecord(req, PurseEnum.AlterType.CHANNEL_SYNC_DOWNSTREAM,
                    PurseEnum.User.CHANNEL, amount, PurseEnum.Type.PURCHASE);
            accountPurseService.addAmount(channelRecordReq);
            // 渠道商采购金充值后，更新服务费 (阈值比较按分, Money → int 分)
            accountPurseConfigDomain.alterChannelNowChargeConfig(accountId, (int) amount.getCent());
        } catch (Exception e) {
            return PlatformResult.fail(e.getMessage());
        }
        return PlatformResult.success();
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #req.targetAccountId + ':' + #req.purseType")
    @Transactional(rollbackFor = Exception.class)
    public void platformRecharge(MemberPurseRechargeReq req) {
        PurseEnum.Type purseType = req.getPurseType();
        // 作用域三要素前置拦截: 目标账户/金额必填, 科目仅限会员余额/CCI (D1)
        ThrowsException.isTrue(req.getTargetAccountId() == null || req.getBizNo() == null || req.getBizNo().isBlank()
                        || Money.isNull(req.getAmount()) || !req.getAmount().greaterThan(Money.ZERO),
                BaseErrorCode.PARAM, "充值参数不完整或金额不合法");
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE && purseType != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "不支持充值的钱包科目: " + purseType);

        PurseEnum.AlterType alterType = resolveRechargeAlterType(purseType);
        // 幂等: bizNo 五元组查重, 锁内执行兜双击/重试/并发窗口
        if (existsRechargeRecord(req, purseType, alterType)) {
            log.warn("会员钱包平台充值重复请求已跳过 bizNo={}", req.getBizNo());
            return;
        }

        AccountPurseAlterRecordReq recordReq = new AccountPurseAlterRecordReq();
        recordReq.setAccountId(req.getTargetAccountId());
        recordReq.setAccountType(PurseEnum.User.MEMBER);
        recordReq.setPurseType(purseType);
        recordReq.setAlterType(alterType);
        recordReq.setAmount(req.getAmount());
        recordReq.setJoinRecordKey(req.getBizNo());
        recordReq.setRemark(req.getRemark());
        // addAmount 计入累计 = 充入余额计入可提现 (D2)
        accountPurseService.addAmount(recordReq);
    }

    /**
     * 充值科目 → 平台充值流水类型映射
     */
    private PurseEnum.AlterType resolveRechargeAlterType(PurseEnum.Type purseType) {
        return switch (purseType) {
            case BALANCE -> PurseEnum.AlterType.BALANCE_PLATFORM_RECHARGE;
            case CCI -> PurseEnum.AlterType.CCI_PLATFORM_RECHARGE;
            default -> throw new PlatformException(BaseErrorCode.PARAM, "不支持充值的钱包科目: " + purseType);
        };
    }

    /**
     * 按 bizNo 五元组查重
     *
     * <p>账户/客户类型/科目/流水类型/幂等键 五元组, 对齐 {@code purseAdd} 幂等口径</p>
     */
    private boolean existsRechargeRecord(MemberPurseRechargeReq req, PurseEnum.Type purseType,
                                         PurseEnum.AlterType alterType) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(req.getTargetAccountId());
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(purseType);
        query.setAlterType(alterType);
        query.setJoinRecordKey(req.getBizNo());
        query.resetQuerySingle();
        return CollUtil.isNotEmpty(accountPurseService.queryAccountPurseAlterRecords(query).getRecords());
    }

    private AccountPurseAlterRecordReq buildAccountPurseAlterRecord(AmountDistributionReq distributionReq,
                                                                    PurseEnum.AlterType alterType,
                                                                    PurseEnum.User accountType,
                                                                    Money amount,
                                                                    PurseEnum.Type purseType) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(distributionReq.getAccountId());
        req.setPurseType(purseType);
        req.setAccountType(accountType);
        req.setAlterType(alterType);
        req.setAmount(amount);
        req.setJoinRecordKey(distributionReq.getOfflineRecordRemark());
        return req;
    }
}
