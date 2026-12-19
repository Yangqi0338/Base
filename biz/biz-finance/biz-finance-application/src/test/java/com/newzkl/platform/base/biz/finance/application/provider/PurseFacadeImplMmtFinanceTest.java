package com.newzkl.platform.base.biz.finance.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcVO;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 财务账户 Facade 查询")
class PurseFacadeImplMmtFinanceTest {

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private PurseService purseService;
    @Mock
    private TripartitePurseDomain tripartitePurseDomain;

    @InjectMocks
    private PurseFacadeImpl purseFacade;

    @Test
    @DisplayName("汇总: 商品席位返回聚合值与单席费用")
    void aggregateGoodsSeatReturnsSeatPrice() {
        PurseAggregateDTO dto = new PurseAggregateDTO();
        dto.setAmount(Money.of(1900L));
        dto.setTotalAmount(Money.of(5000L));
        when(accountPurseDomain.queryPurseAggregate(PurseEnum.Type.GOODS_SEAT)).thenReturn(dto);
        ChannelConfigVO config = new ChannelConfigVO();
        config.setSeatOriginalPrice(Money.of("99"));
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(config);
        PurseAggregateRpcQuery query = new PurseAggregateRpcQuery();
        query.setPurseType(PurseEnum.Type.GOODS_SEAT);

        PurseAggregateRpcVO result = purseFacade.queryPurseAggregate(query);

        assertEquals(1900L, result.getAmount().getCent());
        assertEquals(5000L, result.getTotalAmount().getCent());
        assertEquals(99.0, result.getSeatPrice().getAmount().doubleValue());
    }

    @Test
    @DisplayName("动账记录: 全量查询参数映射及结果回填")
    void alterRecordPageMapsQueryAndResult() {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setAccountId(3L);
        record.setAccountName("渠道商丙");
        record.setAccountHead("head-3");
        record.setPurseType(PurseEnum.Type.PURCHASE);
        record.setAmount(Money.of("12.5"));
        Page<AccountPurseAlterRecordVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(record));
        when(accountPurseDomain.queryAccountPurseAlterRecordsWithAccountName(any())).thenReturn(page);
        AccountAlterRecordRpcQuery query = new AccountAlterRecordRpcQuery();
        query.setPurseType(PurseEnum.Type.PURCHASE);
        query.setJoinRecordKey("ORDER-1");
        query.setPageNo(1);
        query.setPageSize(10);

        Page<AccountAlterRecordRpcVO> result = purseFacade.queryAccountAlterRecordPage(query);

        ArgumentCaptor<AccountPurseAlterRecordQuery> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordQuery.class);
        verify(accountPurseDomain).queryAccountPurseAlterRecordsWithAccountName(captor.capture());
        assertEquals(PurseEnum.Type.PURCHASE, captor.getValue().getPurseType());
        assertEquals("ORDER-1", captor.getValue().getJoinRecordKey());
        assertEquals(null, captor.getValue().getAccountId());
        assertEquals(null, captor.getValue().getAccountType());
        assertEquals(3L, result.getRecords().get(0).getAccountId());
        assertEquals("渠道商丙", result.getRecords().get(0).getAccountName());
        assertEquals("head-3", result.getRecords().get(0).getAccountHead());
    }

    @Test
    @DisplayName("动账记录: 不支持科目拒绝")
    void alterRecordRejectsUnsupportedPurse() {
        AccountAlterRecordRpcQuery query = new AccountAlterRecordRpcQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);

        assertThrows(BusinessException.class, () -> purseFacade.queryAccountAlterRecordPage(query));
    }
}
