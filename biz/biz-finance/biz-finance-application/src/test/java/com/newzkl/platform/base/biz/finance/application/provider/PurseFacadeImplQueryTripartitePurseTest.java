package com.newzkl.platform.base.biz.finance.application.provider;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.CommitInfoExt;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("账户三方钱包 Facade 查询")
class PurseFacadeImplQueryTripartitePurseTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private TripartitePurseDomain tripartitePurseDomain;

    @InjectMocks
    private PurseFacadeImpl purseFacade;

    @Test
    @DisplayName("查询汇付开户记录: 返回银行卡号、账户状态、开户主体与汇付ID")
    void queryAccountTripartitePurse_shouldMapOpenAccountFields() {
        AccountTripartitePurseVO openAccount = new AccountTripartitePurseVO();
        openAccount.setAccountId(ACCOUNT_ID);
        openAccount.setBankNo("622200001234");
        openAccount.setUserStatus(PurseEnum.TripartitePurchaseStatus.NORMAL);
        openAccount.setAccountName("测试主体");
        CommitInfoExt infoExt = new CommitInfoExt();
        infoExt.setHuifuId("HF001");
        openAccount.setCommitInfo(JSONUtil.toJsonStr(Map.of("infoExt", infoExt)));
        when(tripartitePurseDomain.queryOpenAccount(ACCOUNT_ID)).thenReturn(openAccount);

        AccountTripartitePurseRpcVO result = purseFacade.queryAccountTripartitePurse(
                AccountTripartitePurseRpcQuery.of(ACCOUNT_ID));

        assertEquals("622200001234", result.getBankNo());
        assertEquals(PurseEnum.TripartitePurchaseStatus.NORMAL, result.getUserStatus());
        assertEquals("测试主体", result.getAccountName());
        assertEquals("HF001", result.getHuifuId());
        verify(tripartitePurseDomain).queryOpenAccount(ACCOUNT_ID);
    }

    @Test
    @DisplayName("查询汇付开户记录: 无记录返回空对象")
    void queryAccountTripartitePurse_shouldReturnEmptyWhenAbsent() {
        when(tripartitePurseDomain.queryOpenAccount(ACCOUNT_ID)).thenReturn(null);

        AccountTripartitePurseRpcVO result = purseFacade.queryAccountTripartitePurse(
                AccountTripartitePurseRpcQuery.of(ACCOUNT_ID));

        assertNotNull(result);
        assertNull(result.getBankNo());
        assertNull(result.getUserStatus());
        assertNull(result.getAccountName());
    }
}
