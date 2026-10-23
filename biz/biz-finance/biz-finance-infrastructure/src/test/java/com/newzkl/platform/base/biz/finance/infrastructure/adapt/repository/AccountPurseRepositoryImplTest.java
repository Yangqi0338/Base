package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseAlterRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountTripartitePurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseDO;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账户钱包仓储余额写入测试
 *
 * <p>纯 JUnit 5 + Mockito, 不连库; 锁两个已确认缺陷:</p>
 * <ol>
 *   <li>开户 insert 曾直接落 assembler 结果, {@code initAmount} 未映射导致 {@code amount} 写 NULL;</li>
 *   <li>累加/扣减曾用 {@code setIncrBy}/{@code setDecrBy} 生成 {@code amount = amount + x},
 *       历史 NULL 行 {@code NULL + x} 恒为 NULL, 入账/扣款静默失效。</li>
 * </ol>
 *
 * @author KC
 */
@DisplayName("账户钱包仓储: 余额 NULL 兜底")
class AccountPurseRepositoryImplTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次;
     * Money / ExecutorDTO 在裸配置无生产侧自动装配, 显式注册 typehandler
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), AccountPurseDO.class);
    }

    /**
     * 构造被测仓储: 账户三方钱包 / 变动记录 / 账户端口与本次动作无关, 直接 mock
     */
    private AccountPurseRepositoryImpl repository(AccountPurseDAO purseDAO, AccountPurseAssembler assembler) {
        return new AccountPurseRepositoryImpl(
                mock(AccountTripartitePurseDAO.class),
                purseDAO,
                assembler,
                mock(AccountPurseAlterRecordDAO.class),
                mock(AccountApi.class));
    }

    /**
     * 钱包 DAO 桩: getLw 返回真实条件包装器 (带实体类, 供 lambda 列名解析), 不做条件断言
     */
    private AccountPurseDAO purseDAO() {
        AccountPurseDAO dao = mock(AccountPurseDAO.class);
        when(dao.getLw(any(AccountPurseQuery.class)))
                .thenAnswer(invocation -> new BaseLambdaQueryWrapper<AccountPurseDO>(AccountPurseDO.class));
        return dao;
    }

    /**
     * 捕获 insert 入参集合 (MP {@code BaseMapper#insert(Collection)} 批量入口), 返回首条落库实体
     */
    @SuppressWarnings("unchecked")
    private AccountPurseDO captureInserted(AccountPurseDAO purseDAO) {
        ArgumentCaptor<Collection<AccountPurseDO>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(purseDAO).insert(captor.capture());
        return captor.getValue().iterator().next();
    }

    /**
     * 捕获 update 入参包装器, 供断言 set / where 段
     */
    @SuppressWarnings("unchecked")
    private LambdaUpdateWrapper<AccountPurseDO> captureUpdate(AccountPurseDAO purseDAO) {
        ArgumentCaptor<Wrapper<AccountPurseDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(purseDAO).update(captor.capture());
        return (LambdaUpdateWrapper<AccountPurseDO>) captor.getValue();
    }

    @Test
    @DisplayName("addAccountPurse: assembler 未映射 initAmount 时落库写 0 分而非 NULL")
    void addAccountPurse_nullInitAmount_shouldPersistZero() {
        AccountPurseDAO purseDAO = purseDAO();
        AccountPurseAssembler assembler = mock(AccountPurseAssembler.class);
        AddAccountPurseReq req = new AddAccountPurseReq();
        // 显式置空, 覆盖字段默认 Money.ZERO, 复现 MapStruct 未映射时 VO 的 amount/totalAmount 为 null
        req.setInitAmount(null);
        AccountPurseVO vo = new AccountPurseVO();
        when(assembler.req2VO(anyList())).thenReturn(List.of(vo));

        repository(purseDAO, assembler).addAccountPurse(List.of(req));

        AccountPurseDO saved = captureInserted(purseDAO);
        assertNotNull(saved.getAmount(), "amount 不应为 null");
        assertFalse(Money.isNull(saved.getAmount()), "amount 不应落 NULL sentinel");
        assertNotNull(saved.getTotalAmount(), "totalAmount 不应为 null");
        assertFalse(Money.isNull(saved.getTotalAmount()), "totalAmount 不应落 NULL sentinel");
        assertEquals(0L, saved.getAmount().getCent(), "amount 应为 0 分");
        assertEquals(0L, saved.getTotalAmount().getCent(), "totalAmount 应为 0 分");
    }

    @Test
    @DisplayName("addAccountPurse: initAmount 有值时按分写入 amount/totalAmount")
    void addAccountPurse_initAmount_shouldPersistBothColumns() {
        AccountPurseDAO purseDAO = purseDAO();
        AccountPurseAssembler assembler = mock(AccountPurseAssembler.class);
        AddAccountPurseReq req = new AddAccountPurseReq();
        req.setInitAmount(Money.of(Long.valueOf(500L)));
        when(assembler.req2VO(anyList())).thenReturn(List.of(new AccountPurseVO()));

        repository(purseDAO, assembler).addAccountPurse(List.of(req));

        AccountPurseDO saved = captureInserted(purseDAO);
        assertEquals(500L, saved.getAmount().getCent(), "amount 应等于 initAmount 分");
        assertEquals(500L, saved.getTotalAmount().getCent(), "totalAmount 应等于 initAmount 分");
    }

    @Test
    @DisplayName("addAccountPurseAmount: 累加前 COALESCE 归零, 历史 NULL 行不再吞掉入账")
    void addAccountPurseAmount_shouldCoalesceIncrement() {
        AccountPurseDAO purseDAO = purseDAO();
        when(purseDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = repository(purseDAO, mock(AccountPurseAssembler.class))
                .addAccountPurseAmount(new AccountPurseQuery(), Money.of(Long.valueOf(1234L)), false, false);

        assertEquals(1, rows, "应返回实际更新行数");
        String sqlSet = captureUpdate(purseDAO).getSqlSet();
        assertTrue(sqlSet.contains("COALESCE(amount, 0) +"), "余额累加应 COALESCE 兜底, 实际: " + sqlSet);
        assertTrue(sqlSet.contains("COALESCE(total_amount, 0) +"), "累计额累加应 COALESCE 兜底, 实际: " + sqlSet);
        assertTrue(sqlSet.contains("1234"), "入账金额应按分落 SQL, 实际: " + sqlSet);
    }

    @Test
    @DisplayName("subAccountPurseAmount: 扣减前 COALESCE 归零, 且不允许负数时带余额守卫")
    void subAccountPurseAmount_shouldCoalesceDecrementWithGuard() {
        AccountPurseDAO purseDAO = purseDAO();
        when(purseDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = repository(purseDAO, mock(AccountPurseAssembler.class))
                .subAccountPurseAmount(new AccountPurseQuery(), Money.of(Long.valueOf(500L)), false, false, false);

        assertEquals(1, rows, "应返回实际更新行数");
        LambdaUpdateWrapper<AccountPurseDO> wrapper = captureUpdate(purseDAO);
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("COALESCE(amount, 0) -"), "余额扣减应 COALESCE 兜底, 实际: " + sqlSet);
        String where = wrapper.getSqlSegment().toLowerCase();
        assertTrue(where.contains("amount >="), "不允许负数时应有余额守卫, 实际: " + where);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(500L), "守卫值应为扣款额度 (分)");
    }

    @Test
    @DisplayName("subAccountPurseAmount: 允许负数时不带余额守卫, 扣减仍 COALESCE")
    void subAccountPurseAmount_negativeAllowed_shouldSkipGuard() {
        AccountPurseDAO purseDAO = purseDAO();
        when(purseDAO.update(any(Wrapper.class))).thenReturn(1);

        repository(purseDAO, mock(AccountPurseAssembler.class))
                .subAccountPurseAmount(new AccountPurseQuery(), Money.of(Long.valueOf(500L)), false, false, true);

        LambdaUpdateWrapper<AccountPurseDO> wrapper = captureUpdate(purseDAO);
        assertTrue(wrapper.getSqlSet().contains("COALESCE(amount, 0) -"), "扣减仍应 COALESCE 兜底");
        assertFalse(wrapper.getSqlSegment().toLowerCase().contains("amount >="),
                "允许负数时不应出现余额守卫, 实际: " + wrapper.getSqlSegment());
    }
}
