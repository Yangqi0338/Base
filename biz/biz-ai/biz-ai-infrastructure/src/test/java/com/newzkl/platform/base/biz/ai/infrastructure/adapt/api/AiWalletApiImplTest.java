package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 算力钱包端口实现测试
 *
 * <p>锁定三处口径: ①AI 消耗科目为算力, 不再触碰营销金; ②扣减/返还复用 AI 任务专用动账类型;
 * ③财务域扣减失败翻译为算力余额不足错误码</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力钱包端口")
class AiWalletApiImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private PurseFacade purseFacade;

    @InjectMocks
    private AiWalletApiImpl walletApi;

    @Test
    @DisplayName("余额: 读取算力科目的整型 computingNum")
    void computingBalance_shouldReadComputingNum() {
        PurseBalanceRpcVO purse = new PurseBalanceRpcVO();
        purse.setPurseType(PurseEnum.Type.COMPUTING);
        purse.setComputingNum(1500L);
        when(purseFacade.queryAccountPurse(any(AccountPurseRpcQuery.class))).thenReturn(List.of(purse));

        assertEquals(1500L, walletApi.computingBalance(ACCOUNT_ID));
    }

    @Test
    @DisplayName("余额: 科目缺失返回 0")
    void computingBalance_shouldReturnZeroWhenMissing() {
        when(purseFacade.queryAccountPurse(any(AccountPurseRpcQuery.class))).thenReturn(List.of());

        assertEquals(0L, walletApi.computingBalance(ACCOUNT_ID));
    }

    @Test
    @DisplayName("扣减: 算力科目 + AI 任务扣减动账类型")
    void deduct_shouldUseComputingPurseAndDeductAlterType() {
        walletApi.deduct(ACCOUNT_ID, 150L, "T1", "AI生图扣减");

        ArgumentCaptor<PurseAlterRpcReq> captor = ArgumentCaptor.forClass(PurseAlterRpcReq.class);
        verify(purseFacade).purseDeduct(captor.capture());
        PurseAlterRpcReq req = captor.getValue();
        assertEquals(PurseEnum.Type.COMPUTING, req.getPurseType());
        assertEquals(PurseEnum.AlterType.AI_TASK_DEDUCT, req.getAlterType());
        assertEquals(Money.of(150L), req.getAmount());
        assertEquals("T1", req.getBizNo());
        assertEquals("关联单号:{T1},备注:{AI生图扣减}", req.getRemark());
    }

    @Test
    @DisplayName("扣减: 财务域拒绝时翻译为算力余额不足")
    void deduct_shouldTranslateToComputingNotEnough() {
        doThrow(new BusinessException(500, "账户余额不足")).when(purseFacade).purseDeduct(any());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> walletApi.deduct(ACCOUNT_ID, 150L, "T1", "AI生图扣减"));

        assertEquals(2404, exception.getCode());
    }

    @Test
    @DisplayName("返还: 算力科目 + AI 任务返还动账类型")
    void refund_shouldUseComputingPurseAndRefundAlterType() {
        walletApi.refund(ACCOUNT_ID, 150L, "T1", "AI生图失败返还");

        ArgumentCaptor<PurseAlterRpcReq> captor = ArgumentCaptor.forClass(PurseAlterRpcReq.class);
        verify(purseFacade).purseRefund(captor.capture());
        PurseAlterRpcReq req = captor.getValue();
        assertEquals(PurseEnum.Type.COMPUTING, req.getPurseType());
        assertEquals(PurseEnum.AlterType.AI_TASK_REFUND, req.getAlterType());
        assertEquals(Money.of(150L), req.getAmount());
        assertEquals("关联单号:{T1},备注:{AI生图失败返还}", req.getRemark());
    }
}
