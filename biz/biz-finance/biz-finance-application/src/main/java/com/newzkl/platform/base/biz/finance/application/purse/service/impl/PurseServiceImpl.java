package com.newzkl.platform.base.biz.finance.application.purse.service.impl;


import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
    private final AccountApi accountApi;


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

    @Override
    @DistributedLock(key = "'purse:transfer:cci:' + #req.bizNo")
    @Transactional(rollbackFor = Exception.class)
    public void transferCci(CciTransferReq req) {
        Long selfId = SecurityUtils.getAccountId();
        Money amount = req.getAmount();
        // 参数前置拦截: 金额须为正且不能转给自己, 权威余额守卫在 subAmount 出账条件更新 (D1)
        ThrowsException.isTrue(Money.isNull(amount) || !amount.greaterThanZero(),
                BaseErrorCode.PARAM, "转赠金额不合法");
        ThrowsException.isTrue(req.getTargetAccountId() == null || req.getTargetAccountId().equals(selfId),
                BaseErrorCode.PARAM, "转赠对象不合法");

        // 幂等: 转出流水五元组查重, 锁内执行兜双击/重试/并发窗口
        if (existsTransferOutRecord(selfId, req.getBizNo())) {
            log.warn("CCI转赠重复请求已跳过 bizNo={}", req.getBizNo());
            return;
        }

        // 对方必须是 C 端会员账户 (查无即拒绝, 供应商/渠道商等非会员账户同口径拦截)
        ThrowsException.isTrue(accountApi.account(AccountEnum.Client.USER, req.getTargetAccountId()) == null,
                BaseErrorCode.CUSTOM, "对方账户不存在");

        // 转出方余额预检, 提前给明确文案; 权威守卫仍在 subAmount 条件更新
        AccountPurseQuery selfQuery = new AccountPurseQuery();
        selfQuery.setAccountId(selfId);
        selfQuery.setAccountType(PurseEnum.User.MEMBER);
        selfQuery.setPurseType(PurseEnum.Type.CCI);
        List<AccountPurseVO> selfPurseList = accountPurseService.queryAccountPurse(selfQuery);
        Money selfAmount = CollUtil.isEmpty(selfPurseList) ? null : CollUtil.getFirst(selfPurseList).getAmount();
        ThrowsException.isTrue(Money.isNull(selfAmount) || selfAmount.smallerThan(amount),
                BaseErrorCode.CUSTOM, "CCI账户余额不足");

        // 对方 CCI 科目兜底补建 (存量户建户未含 CCI 科目时入账会 0 行命中)
        ensureCciPurse(req.getTargetAccountId());

        // 同事务先出后入: 通用动账链路, bizNo 落两侧流水可追溯
        AccountPurseAlterRecordReq out = new AccountPurseAlterRecordReq();
        out.setAccountId(selfId);
        out.setAccountType(PurseEnum.User.MEMBER);
        out.setPurseType(PurseEnum.Type.CCI);
        out.setAlterType(PurseEnum.AlterType.CCI_TRANSFER_OUT);
        out.setAmount(amount);
        out.setJoinRecordKey(req.getBizNo());
        accountPurseService.subAmount(out);

        AccountPurseAlterRecordReq in = new AccountPurseAlterRecordReq();
        in.setAccountId(req.getTargetAccountId());
        in.setAccountType(PurseEnum.User.MEMBER);
        in.setPurseType(PurseEnum.Type.CCI);
        in.setAlterType(PurseEnum.AlterType.CCI_TRANSFER_IN);
        in.setAmount(amount);
        in.setJoinRecordKey(req.getBizNo());
        accountPurseService.addAmount(in);
    }

    /**
     * 按 bizNo 五元组查转出流水
     *
     * <p>账户/客户类型/科目/流水类型/幂等键 五元组, 对齐 {@code platformRecharge} 幂等口径</p>
     *
     * @param accountId 转出方账号ID
     * @param bizNo     幂等键
     * @return true 已存在同键转出流水
     */
    private boolean existsTransferOutRecord(Long accountId, String bizNo) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(PurseEnum.Type.CCI);
        query.setAlterType(PurseEnum.AlterType.CCI_TRANSFER_OUT);
        query.setJoinRecordKey(bizNo);
        query.resetQuerySingle();
        return CollUtil.isNotEmpty(accountPurseService.queryAccountPurseAlterRecords(query).getRecords());
    }

    /**
     * CCI 科目兜底补建
     *
     * <p>存量会员建户时未含 CCI 科目, 转入前查无即补建零余额科目, 对齐链账户 {@code ensureBlockchainPurse} 口径</p>
     *
     * @param accountId 转入方账号ID
     */
    private void ensureCciPurse(Long accountId) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(PurseEnum.Type.CCI);
        if (CollUtil.isEmpty(accountPurseService.queryAccountPurse(query))) {
            log.info("CCI科目不在户, 兜底补建, accountId : {}", accountId);
            AddAccountPurseReq addReq = new AddAccountPurseReq();
            addReq.setAccountId(accountId);
            addReq.setAccountType(PurseEnum.User.MEMBER);
            addReq.setPurseType(PurseEnum.Type.CCI);
            accountPurseService.addAccountPurse(List.of(addReq));
        }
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
