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
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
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
@Service
@Slf4j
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
    @DistributedLock(key = "'purse:transfer:' + #req.purseType.name() + ':' + #req.bizNo")
    @Transactional(rollbackFor = Exception.class)
    public void transfer(PurseTransferReq req) {
        Long selfId = SecurityUtils.getAccountId();
        PurseEnum.Type purseType = req.getPurseType();
        Money amount = req.getAmount();
        // 参数前置拦截: 科目仅限余额/CCI, 金额须为正且不能转给自己, 权威余额守卫在 subAmount 出账条件更新 (D1)
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE && purseType != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "不支持转赠的钱包科目: " + purseType);
        ThrowsException.isTrue(Money.isNull(amount) || !amount.greaterThanZero(),
                BaseErrorCode.PARAM, "转赠金额不合法");
        ThrowsException.isTrue(req.getTargetAccountId() == null || req.getTargetAccountId().equals(selfId),
                BaseErrorCode.PARAM, "转赠对象不合法");
        // 转赠开关未开放直接拒绝, 与 C 端转赠入口展示同口径 (字典 FISSION_CONFIG 1016)
        checkTransferSwitch(purseType);

        // 幂等: 转出流水五元组查重, 锁内执行兜双击/重试/并发窗口
        if (existsTransferOutRecord(selfId, purseType, req.getBizNo())) {
            log.warn("会员钱包转赠重复请求已跳过 purseType={} bizNo={}", purseType, req.getBizNo());
            return;
        }

        // 对方必须是 C 端会员账户 (查无即拒绝, 供应商/渠道商等非会员账户同口径拦截)
        ThrowsException.isTrue(accountApi.account(AccountEnum.Client.USER, req.getTargetAccountId()) == null,
                BaseErrorCode.CUSTOM, "对方账户不存在");

        // 转出方余额预检, 提前给明确文案; 权威守卫仍在 subAmount 条件更新
        Money selfAmount = queryPurseAmount(selfId, purseType);
        ThrowsException.isTrue(Money.isNull(selfAmount) || selfAmount.smallerThan(amount),
                BaseErrorCode.CUSTOM, purseType == PurseEnum.Type.BALANCE ? "余额账户余额不足" : "CCI账户余额不足");

        // 对方对应科目兜底补建 (存量户建户未含该科目时入账会 0 行命中)
        ensurePurse(req.getTargetAccountId(), purseType);

        // 同事务先出后入: 通用动账链路, bizNo 落两侧流水可追溯
        AccountPurseAlterRecordReq out = new AccountPurseAlterRecordReq();
        out.setAccountId(selfId);
        out.setAccountType(PurseEnum.User.MEMBER);
        out.setPurseType(purseType);
        out.setAlterType(transferAlterType(purseType, true));
        out.setAmount(amount);
        out.setJoinRecordKey(req.getBizNo());
        accountPurseService.subAmount(out);

        AccountPurseAlterRecordReq in = new AccountPurseAlterRecordReq();
        in.setAccountId(req.getTargetAccountId());
        in.setAccountType(PurseEnum.User.MEMBER);
        in.setPurseType(purseType);
        in.setAlterType(transferAlterType(purseType, false));
        in.setAmount(amount);
        in.setJoinRecordKey(req.getBizNo());
        accountPurseService.addAmount(in);
    }

    @Override
    @DistributedLock(key = "'purse:cciWithdraw:' + #req.bizNo")
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public CciCoinWithdrawRes cciCoinWithdraw(CciCoinWithdrawReq req) {
        // 提现入口开关读裂变配置 1016; 未开放直接拒绝, 与 C 端入口展示同口径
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
        ensurePurse(selfId, PurseEnum.Type.BALANCE);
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
     * 校验转赠开关
     *
     * <p>读取裂变配置 {@code FISSION_CONFIG} (1016) 的转赠设置; 配置缺失/设置缺失/开关未开
     * 一律拒绝, 与 C 端转赠入口展示口径一致</p>
     *
     * @param purseType 转赠钱包科目
     */
    private void checkTransferSwitch(PurseEnum.Type purseType) {
        CciActivityConfigVO.TransferSettings settings = dictApi.currentTransferSettings();
        boolean opened = switch (purseType) {
            case BALANCE -> settings != null && Boolean.TRUE.equals(settings.getBalanceTransfer());
            case CCI -> settings != null && Boolean.TRUE.equals(settings.getCciTransfer());
            default -> false;
        };
        ThrowsException.isTrue(!opened, BaseErrorCode.CUSTOM,
                purseType == PurseEnum.Type.BALANCE ? "余额转赠入口未开放" : "CCI转赠入口未开放");
    }

    /**
     * 转赠流水类型映射
     *
     * @param purseType 转赠钱包科目 (作科目合法性校验)
     * @param out       true=转出方出账, false=转入方入账
     * @return 对应方向的转赠流水类型, 币种由动账科目区分
     */
    private PurseEnum.AlterType transferAlterType(PurseEnum.Type purseType, boolean out) {
        return switch (purseType) {
            case BALANCE, CCI -> out ? PurseEnum.AlterType.TRANSFER_OUT : PurseEnum.AlterType.TRANSFER_IN;
            default -> throw new PlatformException(BaseErrorCode.PARAM, "不支持转赠的钱包科目: " + purseType);
        };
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
     * 按 bizNo 五元组查转出流水
     *
     * <p>账户/客户类型/科目/流水类型/幂等键 五元组, 对齐 {@code platformRecharge} 幂等口径</p>
     *
     * @param accountId 转出方账号ID
     * @param purseType 转赠钱包科目
     * @param bizNo     幂等键
     * @return true 已存在同键转出流水
     */
    private boolean existsTransferOutRecord(Long accountId, PurseEnum.Type purseType, String bizNo) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(purseType);
        query.setAlterType(transferAlterType(purseType, true));
        query.setJoinRecordKey(bizNo);
        query.resetQuerySingle();
        return CollUtil.isNotEmpty(accountPurseService.queryAccountPurseAlterRecords(query).getRecords());
    }

    /**
     * 钱包科目兜底补建
     *
     * <p>存量会员建户时可能未含目标科目, 转入前查无即补建零余额科目, 对齐链账户 {@code ensureBlockchainPurse} 口径</p>
     *
     * @param accountId 转入方账号ID
     * @param purseType 钱包科目
     */
    private void ensurePurse(Long accountId, PurseEnum.Type purseType) {
        if (CollUtil.isEmpty(accountPurseService.queryAccountPurse(buildMemberPurseQuery(accountId, purseType)))) {
            log.info("钱包科目不在户, 兜底补建, purseType : {}, accountId : {}", purseType, accountId);
            AddAccountPurseReq addReq = new AddAccountPurseReq();
            addReq.setAccountId(accountId);
            addReq.setAccountType(PurseEnum.User.MEMBER);
            addReq.setPurseType(purseType);
            accountPurseService.addAccountPurse(List.of(addReq));
        }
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
     * 充值科目 → 平台充值流水类型映射
     */
    private PurseEnum.AlterType resolveRechargeAlterType(PurseEnum.Type purseType) {
        return switch (purseType) {
            case BALANCE, CCI -> PurseEnum.AlterType.PLATFORM_RECHARGE;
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
