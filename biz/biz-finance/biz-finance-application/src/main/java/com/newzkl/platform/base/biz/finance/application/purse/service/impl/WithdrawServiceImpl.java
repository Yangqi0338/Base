package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.WithdrawService;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuRollOutReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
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

    private final WithdrawDomain withdrawDomain;
    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigRepository accountPurseConfigRepository;
    private final AccountApi accountApi;

    private static HuiFuRollOutReq buildRollOutReq(RollOutApplyVO rollOutApplyVO) {
        HuiFuRollOutReq rollOutReq = new HuiFuRollOutReq();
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
        // 3、修改账户变动记录remark为审核结果 TODO

        // 4、dev/test 跳过真实汇付出款, 直接置三方成功并写 MOCK 流水号
        if (SecurityContextHolder.isDev()) {
            String mockTradeNo = "MOCK_ROLLOUT_" + rollOutApplyVO.getId();
            withdrawDomain.alterRollOutTripartiteState(rollOutApplyVO.getId(),
                    CommonEnum.YesOrNo.YES.getCode(), mockTradeNo);
            HuiFuRollOutRes mockRes = new HuiFuRollOutRes();
            mockRes.setTradeNo(mockTradeNo);
            mockRes.setRespCode("MOCK_SUCCESS");
            mockRes.setRespState(CommonEnum.YesOrNo.YES);
            mockRes.setRemark("DEV MOCK: skipped HuiFu rollOut");
            return mockRes;
        }

        //5、提现
        HuiFuRollOutReq rollOutReq = buildRollOutReq(rollOutApplyVO);
        return HuiFuMethod.rollOut(rollOutReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollOutApply(RollOutApplyReq req) {
        // 获取渠道商提现配置
        ChannelConfigVO channelConfigVO = accountPurseConfigRepository.defaultChannelConfig();
        // 检查提现申请
        checkRollOutApply(req, channelConfigVO);

        if (!req.getAmount().greaterThanZero()) {
            throw new PlatformException(FinanceErrorCode.NOT_OPEN_ACCOUNT);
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
        return withdrawDomain.rollOutApplyDetail(id);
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

    private void checkRollOutApply(RollOutApplyReq req, ChannelConfigVO channelConfigVO) {
        // 判断是否为渠道商且提现实为总余额
        if (req.getAccountType() == PurseEnum.User.CHANNEL &&
                req.getPurseType() == PurseEnum.Type.GOODS_INCOME) {
            //校验最小提现金额
            if (channelConfigVO.getMinimumWithdrawalAmount().greaterThan(req.getAmount())) {
                throw new PlatformException(FinanceErrorCode.LESS_THAN_MINIMUM_WITHDRAWAL_AMOUNT);
            }

            //查询当日提交的审核中或已通过的转出申请
            RollOutApplyQuery rollOutApplyReq = TransferUtils.transfer(req, RollOutApplyQuery::new);
            rollOutApplyReq.setAccountId(SecurityUtils.getAccountId());
            rollOutApplyReq.setApplyTimeL(DateUtil.beginOfDay(DateUtil.date()).toLocalDateTime());
            rollOutApplyReq.setApplyTimeR(DateUtil.endOfDay(DateUtil.date()).toLocalDateTime());
            rollOutApplyReq.setAuditStateList(Arrays.asList(AuditEnum.WithdrawSate.AUDITING, AuditEnum.WithdrawSate.SUCCESS));
            rollOutApplyReq.resetQueryList();
            List<RollOutApplyVO> rollOutApplyVOS = withdrawDomain.queryRollOutApplyPage(rollOutApplyReq).getRecords();
            //单日申请提现总金额 (分累加)
            long countApplyAmount = rollOutApplyVOS.stream()
                    .mapToLong(v -> v.getApplyAmount().getCent())
                    .sum();
            //校验单日提现最高金额
            if (channelConfigVO.getMaximumDailyWithdrawalAmount().getCent() < countApplyAmount) {
                throw new PlatformException(FinanceErrorCode.GREATER_THAN_MAXIMUM_DAILY_WITHDRAWAL_AMOUNT);
            }

            //填充手续费,提现手续费比例单位为千分制整数，所以需要除以10得出单位为分的手续费
            req.setHandlingFee(req.getAmount().multiply(channelConfigVO.getWithdrawalFee()).divide(10L));
        }
    }

    @Override
    public PlatformResult<Boolean> accountTripartiteWithdraw(AccountWithdrawReq req) {
        return null;
    }

}
