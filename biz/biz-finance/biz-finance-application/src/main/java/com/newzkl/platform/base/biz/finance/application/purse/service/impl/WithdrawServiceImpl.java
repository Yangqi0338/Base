package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.WithdrawService;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuRollOutQueryReq;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuRollOutReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/**
 * 提现业务编排实现
 *
 * @author niu
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WithdrawServiceImpl implements WithdrawService {

    /**
     * 单轮主动查询的申请条数上限
     */
    private static final int ROLL_OUT_SYNC_BATCH = 100;

    private final WithdrawDomain withdrawDomain;
    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigRepository accountPurseConfigRepository;
    private final AccountApi accountApi;
    private final DictApi dictApi;
    private final CciIncomeDomain cciIncomeDomain;

    private static HuiFuRollOutReq buildRollOutReq(RollOutApplyVO rollOutApplyVO) {
        HuiFuRollOutReq rollOutReq = new HuiFuRollOutReq();
        // 余额/CCI 已分流线下, 走汇付的仅其余科目, 按申请全额打款
        rollOutReq.setApplyAmount(rollOutApplyVO.getApplyAmount());
        rollOutReq.setHuifuId(rollOutApplyVO.getTripartiteAccountId());
        rollOutReq.setRollOutId(rollOutApplyVO.getId());
        return rollOutReq;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HuiFuRollOutRes rollOutApplyAudit(RollOutApplyAuditReq req) {
        // 1、保存审核结果
        if (!withdrawDomain.rollOutApplyAudit(req)) {
            return new HuiFuRollOutRes();
        }
        RollOutApplyVO rollOutApplyVO = withdrawDomain.rollOutApplyDetail(req.getRollOutApplyId());
        // 2、审核不通过，退回收益余额
        if (req.getAuditSate() == AuditEnum.State.FAIL) {
            AccountPurseAlterRecordReq recordReq = buildAccountPurseAlterRecord(rollOutApplyVO);
            accountPurseService.refundAddAmount(recordReq);
            return new HuiFuRollOutRes();
        }
        // 算力不可提现: 存量算力申请禁止出款; 拒绝分支已在上方退还算力
        ThrowsException.isTrue(rollOutApplyVO.getPurseType() == PurseEnum.Type.COMPUTING,
                FinanceErrorCode.COMPUTING_WITHDRAW_NOT_ALLOWED);

        // 3、修改账户变动记录remark为审核结果 TODO

        //4、CCI币提现: 审核通过时按当时资金池单价换算, 手续费按CCI资金池配置, 到账金额直接入余额, 不走汇付
        if (rollOutApplyVO.getPurseType() == PurseEnum.Type.CCI_COIN) {
            CciWithdrawReq cciWithdrawReq = new CciWithdrawReq();
            cciWithdrawReq.setBizNo(rollOutApplyVO.getCode());
            cciWithdrawReq.setQuantity(rollOutApplyVO.getApplyAmount().getAmount());
            CciWithdrawRes cciWithdrawRes = cciIncomeDomain.withdraw(cciWithdrawReq);
            withdrawDomain.alterRollOutHandlingFee(rollOutApplyVO.getId(), cciWithdrawRes.getFeeAmount());
            ensureMemberPurse(rollOutApplyVO.getCreatorId(), PurseEnum.Type.BALANCE);
            AccountPurseAlterRecordReq in = new AccountPurseAlterRecordReq();
            in.setAccountId(rollOutApplyVO.getCreatorId());
            in.setAccountType(PurseEnum.User.MEMBER);
            in.setPurseType(PurseEnum.Type.BALANCE);
            in.setAlterType(PurseEnum.AlterType.CCI_COIN_WITHDRAW);
            in.setAmount(cciWithdrawRes.getCreditedAmount());
            in.setJoinRecordKey(rollOutApplyVO.getCode());
            in.setRemark("CCI币提现到账");
            accountPurseService.addAmount(in);
            withdrawDomain.alterRollOutTripartiteState(rollOutApplyVO.getId(),
                    CommonEnum.YesOrNo.YES.getCode(), null);
            return new HuiFuRollOutRes();
        }
        //5、出款路由: 余额/CCI 提现打款走线下, 审核通过即置已到账, 不调汇付
        // (申请时已全额扣款, 单号留空; where 仅命中未到账行, 重复回写天然幂等)
        if (rollOutApplyVO.getPurseType() == PurseEnum.Type.BALANCE
                || rollOutApplyVO.getPurseType() == PurseEnum.Type.CCI) {
            withdrawDomain.alterRollOutTripartiteState(rollOutApplyVO.getId(),
                    CommonEnum.YesOrNo.YES.getCode(), null);
            return new HuiFuRollOutRes();
        }
        //5、汇付打款 (其余科目, dev 亦走真实汇付, 出款金额由 HuiFuMethod.decorateAmount 降为测试值, 真实金额随 remark 上报)
        HuiFuRollOutReq rollOutReq = buildRollOutReq(rollOutApplyVO);
        HuiFuRollOutRes rollOutRes = HuiFuMethod.rollOut(rollOutReq);
        // 到账态只在 trans_stat=S 时回写: isSuccess 仅表达「请求已被汇付受理」,
        // 00000100(处理中) 同样算受理成功, 单凭它置「已到账」会把未到账的提现单标成已到账
        if (rollOutRes.isSuccess() && HuiFuMethod.TRANS_STAT_SUCCESS.equals(rollOutRes.getTransStat())) {
            withdrawDomain.alterRollOutTripartiteState(rollOutApplyVO.getId(),
                    CommonEnum.YesOrNo.YES.getCode(), rollOutRes.getTripartiteNo());
        }
        return rollOutRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollOutApply(RollOutApplyReq req) {
        // 算力仅用于 AI 消耗, 不允许转出提现; 须在扣款与落申请前拦截
        ThrowsException.isTrue(req.getPurseType() == PurseEnum.Type.COMPUTING,
                FinanceErrorCode.COMPUTING_WITHDRAW_NOT_ALLOWED);

        // 会员余额/CCI 提现开关未开放直接拒绝, 与 C 端提现入口展示同口径 (字典 FISSION_CONFIG 1016)
        checkWithdrawSwitch(req);

        // 获取渠道商提现配置
        ChannelConfigVO channelConfigVO = accountPurseConfigRepository.defaultChannelConfig();
        // 检查提现申请
        checkRollOutApply(req, channelConfigVO);

        ThrowsException.isFalse(req.getAmount().greaterThanZero(), FinanceErrorCode.NOT_OPEN_ACCOUNT);
        if (req.getPurseType() == PurseEnum.Type.CCI_COIN) {
            checkCciCoinBalance(req);
        }
        // 根据角色code获取客户类型
        PurseEnum.User accountType = req.getAccountType();
        if (accountType == PurseEnum.User.SUPPLIER) {
            // limitAmount 为分 Integer 门槛
            Integer restrict = accountApi.limitAmount(SecurityUtils.getAccountId());
            if (restrict > 0 && req.getAmount().smallerThan(Money.of(restrict))) {
                return;
            }
        }

        // 1、扣减收益余额
        AccountPurseAlterRecordReq recordReq = buildAccountPurseAlterRecord(req);

        accountPurseService.subAmount(recordReq);
        // 2、保存申请 (三方钱包只增不查, tripartiteAccountId 由前端传入)
        req.setAccountType(accountType);
        withdrawDomain.rollOutApply(req);
    }

    @Override
    public RollOutApplyVO rollOut(Long id) {
        return withdrawDomain.queryRollOutApplyDetailWithApplicant(id);
    }

    private AccountPurseAlterRecordReq buildAccountPurseAlterRecord(RollOutApplyReq rollOutApplyVO) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(SecurityUtils.getAccountId());
        req.setPurseType(rollOutApplyVO.getPurseType());
        req.setAccountType(rollOutApplyVO.getAccountType());
        req.setAlterType(PurseEnum.AlterType.ROLL_OUT);
        req.setAmount(rollOutApplyVO.getAmount());
        return req;
    }

    private AccountPurseAlterRecordReq buildAccountPurseAlterRecord(RollOutApplyVO rollOutApplyVO) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(rollOutApplyVO.getCreatorId());
        req.setPurseType(rollOutApplyVO.getPurseType());
        req.setAccountType(rollOutApplyVO.getAccountType());
        req.setAlterType(PurseEnum.AlterType.ROLL_OUT_REFUSE);
        req.setAmount(rollOutApplyVO.getApplyAmount());
        req.setJoinRecordKey(rollOutApplyVO.getCode());
        return req;
    }

    private void checkCciCoinBalance(RollOutApplyReq req) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(SecurityUtils.getAccountId());
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(PurseEnum.Type.CCI_COIN);
        List<AccountPurseVO> purses = accountPurseService.queryAccountPurse(query);
        Money balance = CollUtil.isEmpty(purses) ? null : CollUtil.getFirst(purses).getAmount();
        ThrowsException.isTrue(Money.isNull(balance) || balance.smallerThan(req.getAmount()),
                BaseErrorCode.CUSTOM, "CCI币账户余额不足");
    }

    /**
     * 保障会员钱包科目存在
     *
     * @param accountId 账号ID
     * @param purseType 钱包科目
     */
    private void ensureMemberPurse(Long accountId, PurseEnum.Type purseType) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(accountId);
        query.setAccountType(PurseEnum.User.MEMBER);
        query.setPurseType(purseType);
        if (CollUtil.isNotEmpty(accountPurseService.queryAccountPurse(query))) {
            return;
        }
        AddAccountPurseReq addReq = new AddAccountPurseReq();
        addReq.setAccountId(accountId);
        addReq.setAccountType(PurseEnum.User.MEMBER);
        addReq.setPurseType(purseType);
        addReq.setInitAmount(Money.ZERO);
        accountPurseService.addAccountPurse(List.of(addReq));
    }

    /**
     * 校验会员提现开关
     *
     * <p>读取裂变配置 {@code FISSION_CONFIG} (1016) 的提现设置; 配置缺失/设置缺失/开关未开
     * 一律拒绝, 与 C 端提现入口展示口径一致; 仅约束会员余额/CCI/CCI币提现, 渠道商等其余角色口径不变</p>
     *
     * @param req 转出申请
     */
    private void checkWithdrawSwitch(RollOutApplyReq req) {
        if (req.getAccountType() != PurseEnum.User.MEMBER
                || (req.getPurseType() != PurseEnum.Type.BALANCE
                && req.getPurseType() != PurseEnum.Type.CCI
                && req.getPurseType() != PurseEnum.Type.CCI_COIN)) {
            return;
        }
        if (req.getPurseType() == PurseEnum.Type.CCI_COIN) {
            ThrowsException.isTrue(!dictApi.cciCoinWithdrawEnabled(), BaseErrorCode.CUSTOM, "CCI币提现入口未开放");
            return;
        }
        CciActivityConfigVO.WithdrawSettings settings = dictApi.currentWithdrawSettings();
        boolean opened = req.getPurseType() == PurseEnum.Type.BALANCE
                ? settings != null && Boolean.TRUE.equals(settings.getBalanceWithdraw())
                : settings != null && Boolean.TRUE.equals(settings.getCciWithdraw());
        ThrowsException.isTrue(!opened, BaseErrorCode.CUSTOM,
                req.getPurseType() == PurseEnum.Type.BALANCE ? "余额提现入口未开放" : "CCI提现入口未开放");
    }

    private void checkRollOutApply(RollOutApplyReq req, ChannelConfigVO channelConfigVO) {
        // 渠道商分润提现与会员余额提现共用同一套提现规则配置 (CHANNEL_CONFIG)
        boolean sharedRule = (req.getAccountType() == PurseEnum.User.CHANNEL
                && req.getPurseType() == PurseEnum.Type.GOODS_INCOME)
                || (req.getAccountType() == PurseEnum.User.MEMBER
                && req.getPurseType() == PurseEnum.Type.BALANCE);
        // 判断是否命中共用提现规则
        if (sharedRule) {
            //校验最小提现金额
            ThrowsException.isTrue(channelConfigVO.getMinimumWithdrawalAmount().greaterThan(req.getAmount()), FinanceErrorCode.LESS_THAN_MINIMUM_WITHDRAWAL_AMOUNT);

            //查询当日提交的审核中或已通过的转出申请
            RollOutApplyQuery rollOutApplyReq = TransferUtils.transfer(req, RollOutApplyQuery::new);
            rollOutApplyReq.setAccountId(SecurityUtils.getAccountId());
            rollOutApplyReq.setApplyTimeL(DateUtil.beginOfDay(DateUtil.date()).toLocalDateTime());
            rollOutApplyReq.setApplyTimeR(DateUtil.endOfDay(DateUtil.date()).toLocalDateTime());
            rollOutApplyReq.setAuditStateList(Arrays.asList(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS));
            rollOutApplyReq.resetQueryList();
            List<RollOutApplyVO> rollOutApplyVOS = withdrawDomain.queryRollOutApplyPage(rollOutApplyReq).getRecords();
            //单日申请提现总金额 (分累加)
            long countApplyAmount = rollOutApplyVOS.stream()
                    .mapToLong(v -> v.getApplyAmount().getCent())
                    .sum();
            //校验单日提现最高金额
            ThrowsException.isTrue(channelConfigVO.getMaximumDailyWithdrawalAmount().getCent() < countApplyAmount, FinanceErrorCode.GREATER_THAN_MAXIMUM_DAILY_WITHDRAWAL_AMOUNT);

            //填充手续费,提现手续费比例单位为千分制整数，所以需要除以10得出单位为分的手续费
            req.setHandlingFee(req.getAmount().multiply(channelConfigVO.getWithdrawalFee()).divide(10L));
        }
    }

    @Override
    public PlatformResult<Boolean> accountTripartiteWithdraw(AccountWithdrawReq req) {
        return null;
    }

    @Override
    public boolean syncRollOutState(Long applyId, String tripartiteTradeNo, String transStat) {
        if (HuiFuMethod.TRANS_STAT_SUCCESS.equals(transStat)) {
            withdrawDomain.alterRollOutTripartiteState(applyId, CommonEnum.YesOrNo.YES.getCode(), tripartiteTradeNo);
            return true;
        }
        if (HuiFuMethod.TRANS_STAT_FAIL.equals(transStat)) {
            // 到账态只有「未到账/已到账」二态, 失败暂不外显, 先留痕待业务定退汇口径
            log.error("汇付转出失败, applyId={}, tripartiteTradeNo={}", applyId, tripartiteTradeNo);
            return true;
        }
        return false;
    }

    @Override
    public int syncRollOutStates() {
        List<RollOutApplyVO> pendingList = withdrawDomain.pendingTripartiteRollOut(ROLL_OUT_SYNC_BATCH);
        int synced = 0;
        for (RollOutApplyVO apply : pendingList) {
            if (apply.getAuditTime() == null) {
                log.warn("转出申请缺少审核时间, 无法按原交易日期查询, applyId={}", apply.getId());
                continue;
            }
            try {
                HuiFuRollOutQueryReq queryReq = new HuiFuRollOutQueryReq();
                queryReq.setHuifuId(apply.getTripartiteAccountId());
                queryReq.setOrgReqDate(apply.getAuditTime().format(DateTimeFormatter.BASIC_ISO_DATE));
                queryReq.setOrgReqSeqId(String.valueOf(apply.getId()));
                HuiFuRollOutRes queryRes = HuiFuMethod.rollOutQuery(queryReq);
                if (queryRes.isSuccess() && syncRollOutState(apply.getId(), queryRes.getTripartiteNo(), queryRes.getTransStat())
                        && HuiFuMethod.TRANS_STAT_SUCCESS.equals(queryRes.getTransStat())) {
                    synced++;
                }
            } catch (Exception e) {
                log.error("转出进度查询失败, applyId={}", apply.getId(), e);
            }
        }
        return synced;
    }

}
