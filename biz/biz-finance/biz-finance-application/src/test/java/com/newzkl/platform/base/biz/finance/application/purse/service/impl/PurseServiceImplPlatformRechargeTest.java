package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code PurseServiceImpl} 会员钱包平台充值测试
 *
 * <p>锁定口径: 仅会员的余额/CCI 两科目直接入账 (计入可提现累计), 无审核;
 * bizNo 五元组幂等查重, 重复提交跳过不入账</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员钱包平台充值")
class PurseServiceImplPlatformRechargeTest {

    private static final long TARGET_ACCOUNT_ID = 8001L;
    private static final String BIZ_NO = "RC202611250001";

    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    private PurseServiceImpl purseService;

    @BeforeEach
    void setUp() {
        purseService = new PurseServiceImpl(accountPurseService, accountPurseConfigDomain, accountApi, dictApi,
                cciIncomeDomain);
    }

    @Test
    @DisplayName("余额充值: 正常入账, 流水类型=余额平台充值, bizNo 落幂等键")
    void rechargeBalanceShouldAddAmountWithBalanceAlterType() {
        Money amount = Money.of(10000L);
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, amount);
        mockNoExistingRecord();

        purseService.platformRecharge(req);

        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseService).addAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue();
        assertEquals(TARGET_ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.User.MEMBER, record.getAccountType());
        assertEquals(PurseEnum.Type.BALANCE, record.getPurseType());
        assertEquals(PurseEnum.AlterType.PLATFORM_RECHARGE, record.getAlterType());
        assertEquals(amount, record.getAmount());
        assertEquals(BIZ_NO, record.getJoinRecordKey());
    }

    @Test
    @DisplayName("CCI充值: 正常入账, 流水类型=CCI平台充值")
    void rechargeCciShouldAddAmountWithCciAlterType() {
        Money amount = Money.of(500L);
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.CCI, amount);
        mockNoExistingRecord();

        purseService.platformRecharge(req);

        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseService).addAmount(captor.capture());
        assertEquals(PurseEnum.Type.CCI, captor.getValue().getPurseType());
        assertEquals(PurseEnum.AlterType.PLATFORM_RECHARGE, captor.getValue().getAlterType());
    }

    @Test
    @DisplayName("幂等: 同 bizNo 已有入账流水时跳过, 不再动账")
    void rechargeShouldSkipWhenBizNoAlreadyRecorded() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, Money.of(10000L));
        AccountPurseAlterRecordVO existing = new AccountPurseAlterRecordVO();
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(existing));
        when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class))).thenReturn(page);

        purseService.platformRecharge(req);

        verify(accountPurseService, never()).addAmount(any());
    }

    @Test
    @DisplayName("非法科目: 采购金等其他科目被作用域前置拦截拒绝, 不动账")
    void rechargeShouldRejectUnsupportedPurseType() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.PURCHASE, Money.of(10000L));

        assertThrows(BusinessException.class, () -> purseService.platformRecharge(req));
        verifyNoInteractions(accountPurseService);
    }

    @Test
    @DisplayName("金额为0: 直接拒绝, 不动账")
    void rechargeShouldRejectZeroAmount() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, Money.ZERO);

        assertThrows(BusinessException.class, () -> purseService.platformRecharge(req));
        verifyNoInteractions(accountPurseService);
    }

    @Test
    @DisplayName("缺幂等键 bizNo: 直接拒绝, 不动账")
    void rechargeShouldRejectBlankBizNo() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, Money.of(10000L));
        req.setBizNo(" ");

        assertThrows(BusinessException.class, () -> purseService.platformRecharge(req));
        verifyNoInteractions(accountPurseService);
    }

    @Test
    @DisplayName("缺目标账户: 直接拒绝, 不动账")
    void rechargeShouldRejectMissingTargetAccount() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, Money.of(10000L));
        req.setTargetAccountId(null);

        assertThrows(BusinessException.class, () -> purseService.platformRecharge(req));
        verifyNoInteractions(accountPurseService);
    }

    @Test
    @DisplayName("异常文案错误码: 参数类拒绝落 BaseErrorCode.PARAM")
    void rechargeShouldRejectWithParamErrorCode() {
        MemberPurseRechargeReq req = buildReq(PurseEnum.Type.BALANCE, Money.of(10000L));
        req.setBizNo(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> purseService.platformRecharge(req));
        assertEquals(BaseErrorCode.PARAM.getCode(), ex.getCode());
    }

    private MemberPurseRechargeReq buildReq(PurseEnum.Type purseType, Money amount) {
        MemberPurseRechargeReq req = new MemberPurseRechargeReq();
        req.setTargetAccountId(TARGET_ACCOUNT_ID);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setBizNo(BIZ_NO);
        req.setRemark("平台充值测试");
        return req;
    }

    private void mockNoExistingRecord() {
        when(accountPurseService.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(new Page<>());
    }
}
