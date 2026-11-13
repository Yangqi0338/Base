package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseAlterRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountTripartitePurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseAlterRecordDO;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAssembler;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账户仓储套餐限购统计测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账户仓储: 套餐购买次数去重统计")
class AccountPurseRepositoryImplTest {

    @Mock
    private AccountTripartitePurseDAO accountTripartitePurseDAO;

    @Mock
    private AccountPurseDAO accountPurseDAO;

    @Mock
    private AccountPurseAssembler accountPurseAssembler;

    @Mock
    private AccountPurseAlterRecordDAO accountPurseAlterRecordDAO;

    @Mock
    private AccountApi accountApi;

    @InjectMocks
    private AccountPurseRepositoryImpl accountPurseRepository;

    @Test
    @DisplayName("套餐ID为空不查库")
    void shouldSkipEmptyPackageIds() {
        assertEquals(0L, accountPurseRepository.countPackagePurchases(1L, PurseEnum.User.SUPPLIER, List.of()));
        verify(accountPurseAlterRecordDAO, never()).selectMaps(any());
    }

    @Test
    @DisplayName("按购买单号去重统计并过滤账号、身份类型与套餐")
    void shouldCountDistinctPurchaseKey() {
        when(accountPurseAlterRecordDAO.selectMaps(any()))
                .thenReturn(List.of(Map.of("packagePurchaseCount", 2L)));

        long count = accountPurseRepository.countPackagePurchases(90001L, PurseEnum.User.SUPPLIER,
                List.of(100L, 200L));

        assertEquals(2L, count);
        ArgumentCaptor<Wrapper<AccountPurseAlterRecordDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(accountPurseAlterRecordDAO).selectMaps(captor.capture());
        QueryWrapper<AccountPurseAlterRecordDO> wrapper = (QueryWrapper<AccountPurseAlterRecordDO>) captor.getValue();
        assertEquals("COUNT(DISTINCT join_record_key) AS packagePurchaseCount", wrapper.getSqlSelect());
        String whereSql = wrapper.getTargetSql();
        assertTrue(whereSql.contains("account_id"));
        assertTrue(whereSql.contains("account_type"));
        assertTrue(whereSql.contains("join_record_id"));
        assertTrue(whereSql.contains("alter_type"));
    }

    @Test
    @DisplayName("无流水时返回0")
    void shouldReturnZeroWhenNoRows() {
        when(accountPurseAlterRecordDAO.selectMaps(any())).thenReturn(List.of());

        assertEquals(0L, accountPurseRepository.countPackagePurchases(90001L, PurseEnum.User.CHANNEL,
                List.of(100L)));
    }
}
