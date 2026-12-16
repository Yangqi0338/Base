package com.newzkl.platform.base.biz.finance.application.purse.service.impl;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciCoinWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 采购金分配编排实现 (平台线下)
 *
 * @author niu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurseServiceImpl implements PurseService {

    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final AccountApi accountApi;
    private final DictApi dictApi;
    private final CciIncomeDomain cciIncomeDomain;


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
    @DistributedLock(key = "'purse:cciWithdraw:' + #req.bizNo")
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public CciCoinWithdrawRes cciCoinWithdraw(CciCoinWithdrawReq req) {
        // 提现入口开关未开放直接拒绝, 与 C 端入口展示同口径
        ThrowsException.isTrue(!dictApi.cciCoinWithdrawEnabled(), BaseErrorCode.CUSTOM, "CCI币提现入口未开放");
        ThrowsException.isTrue(StrUtil.isBlank(req.getBizNo()) || req.getQuantity() == null
                        || req.getQuantity().signum() <= 0,
                BaseErrorCode.PARAM, "CCI币提现参数不完整或数量不合法");
        Long selfId = SecurityUtils.getAccountId();
        // 幂等: 同 bizNo 出账流水五元组查重, 锁内执行兜双击/重试/并发窗口
        if (existsCciCoinWithdrawRecord(selfId, req.getBizNo())) {
            log.warn("CCI币提现重复请求已跳过 bizNo={}", req.getBizNo());
            return null;
        }
        Money quantity = Money.of(req.getQuantity());
        Money selfAmount = queryPurseAmount(selfId, PurseEnum.Type.CCI_COIN);
        ThrowsException.isTrue(Money.isNull(selfAmount) || selfAmount.smallerThan(quantity),
                BaseErrorCode.CUSTOM, "CCI币账户余额不足");
        CciWithdrawReq withdrawReq = new CciWithdrawReq();
        withdrawReq.setBizNo(req.getBizNo());
        withdrawReq.setQuantity(req.getQuantity());
        CciWithdrawRes withdrawRes = cciIncomeDomain.withdraw(withdrawReq);
        // 同事务先出账 CCI 币再入账金豆, bizNo 落两侧流水可追溯
        AccountPurseAlterRecordReq out = new AccountPurseAlterRecordReq();
        out.setAccountId(selfId);
        out.setAccountType(PurseEnum.User.MEMBER);
        out.setPurseType(PurseEnum.Type.CCI_COIN);
        out.setAlterType(PurseEnum.AlterType.CCI_COIN_WITHDRAW);
        out.setAmount(quantity);
        out.setJoinRecordKey(req.getBizNo());
        out.setRemark("CCI币提现出账");
        accountPurseService.subAmount(out);
        AccountPurseAlterRecordReq in = new AccountPurseAlterRecordReq();
        in.setAccountId(selfId);
        in.setAccountType(PurseEnum.User.MEMBER);
        in.setPurseType(PurseEnum.Type.BALANCE);
        in.setAlterType(PurseEnum.AlterType.CCI_COIN_WITHDRAW);
        in.setAmount(withdrawRes.getCreditedAmount());
        in.setJoinRecordKey(req.getBizNo());
        in.setRemark("CCI币提现到账");
        // 金豆 (余额) 账户存量会员可能未建行, 入账前兜底补建
        ensureMemberPurse(selfId, PurseEnum.Type.BALANCE);
        accountPurseService.addAmount(in);
        return TransferUtils.transfer(withdrawRes, CciCoinWithdrawRes.class);
    }

    /**
     * 按 bizNo 五元组查提现出账流水
     *
     * <p>账户/客户类型/科目/流水类型/幂等键 五元组, 对齐转赠出账查重口径</p>
     *
     * @param accountId 提现会员账号ID
     * @param bizNo 幂等键
     * @return true 已存在同键出账流水
     */
    private boolean existsCciCoinWithdrawRecord(Long accountId, String bizNo) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(PurseEnum.Type.CCI_COIN);
        query.setAlterType(PurseEnum.AlterType.CCI_COIN_WITHDRAW);
        query.setJoinRecordKey(bizNo);
        query.resetQuerySingle();
        return CollUtil.isNotEmpty(accountPurseService.queryAccountPurseAlterRecords(query).getRecords());
    }

    /**
     * 查询会员钱包科目余额
     *
     * @param accountId 账号ID
     * @param purseType 钱包科目
     * @return 科目余额, 不在户返回 null
     */
    private Money queryPurseAmount(Long accountId, PurseEnum.Type purseType) {
        List<AccountPurseVO> purseList = accountPurseService.queryAccountPurse(buildMemberPurseQuery(accountId, purseType));
        return CollUtil.isEmpty(purseList) ? null : CollUtil.getFirst(purseList).getAmount();
    }

    /**
     * 构造会员钱包科目查询
     *
     * @param accountId 账号ID
     * @param purseType 钱包科目
     * @return 会员账户指定科目的钱包查询
     */
    private AccountPurseQuery buildMemberPurseQuery(Long accountId, PurseEnum.Type purseType) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(purseType);
        return query;
    }

    /**
     * 保障会员钱包科目存在
     *
     * <p>存量会员可能未建目标科目行, 首次入账前查询并补建零余额科目; 调用方处于事务与
     * 分布式锁内, 同账号同科目的补建串行化</p>
     *
     * @param accountId 账号ID
     * @param purseType 钱包科目
     */
    private void ensureMemberPurse(Long accountId, PurseEnum.Type purseType) {
        if (CollUtil.isNotEmpty(accountPurseService.queryAccountPurse(buildMemberPurseQuery(accountId, purseType)))) {
            return;
        }
        AddAccountPurseReq addReq = new AddAccountPurseReq();
        addReq.setAccountId(accountId);
        addReq.setAccountType(PurseEnum.User.MEMBER);
        addReq.setPurseType(purseType);
        addReq.setInitAmount(Money.ZERO);
        accountPurseService.addAccountPurse(List.of(addReq));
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
