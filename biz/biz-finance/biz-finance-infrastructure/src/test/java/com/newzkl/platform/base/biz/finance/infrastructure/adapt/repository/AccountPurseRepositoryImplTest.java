package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseAlterRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountTripartitePurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseAlterRecordDO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseDO;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseExt;
import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.type.TypeHandler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @SuppressWarnings({"unchecked", "rawtypes"})
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        TypeHandler<PurseExt> extHandler = (TypeHandler) new JacksonTypeHandler(PurseExt.class);
        configuration.getTypeHandlerRegistry().register(PurseExt.class, extHandler);
        TypeHandler<ExecutorDTO> executorHandler = (TypeHandler) new JacksonTypeHandler(ExecutorDTO.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, executorHandler);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), AccountPurseDO.class);
    }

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

    @Test
    @DisplayName("到期清理保留永久明细并只扣减过期额度")
    void shouldRetainPermanentTermAmountWhenCleaningExpired() {
        LocalDateTime now = LocalDateTime.now();
        TermAmountVO permanent = term(PurseEnum.TermType.GIFT, null, 3L);
        TermAmountVO expired = term(PurseEnum.TermType.BASE, now.minusHours(1), 2L);
        AccountPurseDO account = account(1L, 5L, 2L, now.minusHours(1), List.of(permanent, expired));
        when(accountPurseDAO.selectList(any())).thenReturn(List.of(account));
        when(accountPurseDAO.update(any(LambdaUpdateWrapper.class))).thenReturn(1);

        int cleaned = accountPurseRepository.cleanExpiredTermAmount();

        assertEquals(1, cleaned);
        LambdaUpdateWrapper<AccountPurseDO> wrapper = captureUpdateWrapper();
        assertTrue(wrapper.getSqlSet().contains("term_amount - 2"));
        assertTrue(wrapper.getSqlSet().contains("amount - 2"));
        PurseExt ext = captureExt(wrapper);
        assertEquals(1, ext.getExpireTimes().size());
        assertNull(ext.getExpireTimes().get(0).getTime());
        assertEquals(Money.of(3L), ext.getExpireTimes().get(0).getAmount());
    }

    @Test
    @DisplayName("限时明细按到期时间升序核销")
    void shouldWriteOffEarliestTermFirst() {
        LocalDateTime now = LocalDateTime.now();
        TermAmountVO gift = term(PurseEnum.TermType.GIFT, now.plusHours(48), 2L);
        TermAmountVO base = term(PurseEnum.TermType.BASE, now.plusHours(24), 10L);
        AccountPurseDO account = account(1L, 12L, 12L, now.plusHours(24), List.of(gift, base));
        when(accountPurseDAO.selectOne(any())).thenReturn(account);
        when(accountPurseDAO.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(AccountPurseDO.class));
        when(accountPurseDAO.update(any(LambdaUpdateWrapper.class))).thenReturn(1);

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(1L);
        query.setAccountType(PurseEnum.User.SUPPLIER);
        query.setPurseType(PurseEnum.Type.GOODS_SEAT);
        int rows = accountPurseRepository.subAccountPurseAmount(query, Money.of(5L), true,
                PurseEnum.Type.GOODS_SEAT);

        assertEquals(1, rows);
        ArgumentCaptor<AccountPurseDO> extCaptor = ArgumentCaptor.forClass(AccountPurseDO.class);
        verify(accountPurseDAO).update(extCaptor.capture(), any(LambdaUpdateWrapper.class));
        PurseExt ext = extCaptor.getValue().getExt();
        assertEquals(2, ext.getExpireTimes().size());
        assertEquals(PurseEnum.TermType.BASE, ext.getExpireTimes().get(0).getType());
        assertEquals(Money.of(5L), ext.getExpireTimes().get(0).getAmount());
        assertEquals(PurseEnum.TermType.GIFT, ext.getExpireTimes().get(1).getType());
        assertEquals(Money.of(2L), ext.getExpireTimes().get(1).getAmount());
    }

    @Test
    @DisplayName("查询赠送额度: 汇总 GIFT 明细并限套餐额度科目")
    void shouldExposeGiftAmountFromGiftDetails() {
        LocalDateTime now = LocalDateTime.now();
        AccountPurseDO goodsSeat = account(1L, 10L, 7L, now.plusHours(1), List.of(
                term(PurseEnum.TermType.GIFT, null, 3L),
                term(PurseEnum.TermType.GIFT, now.plusHours(1), 2L),
                term(PurseEnum.TermType.BASE, now.plusHours(2), 5L)));
        goodsSeat.setPurseType(PurseEnum.Type.GOODS_SEAT);
        AccountPurseDO marketing = account(2L, 10L, 5L, now.plusHours(1), List.of(
                term(PurseEnum.TermType.GIFT, now.plusHours(1), 5L)));
        marketing.setPurseType(PurseEnum.Type.MARKETING);
        when(accountPurseDAO.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(AccountPurseDO.class));
        when(accountPurseDAO.selectList(any())).thenReturn(List.of(goodsSeat, marketing));

        List<AccountPurseVO> result = accountPurseRepository.queryAccountPurse(new AccountPurseQuery());

        assertEquals(Money.of(5L), result.get(0).getGiftAmount());
        assertNull(result.get(1).getGiftAmount());
    }

    @Test
    @DisplayName("新增永久赠送: 只落 GIFT 明细, 不增加限时额度")
    void shouldNotIncreaseTermAmountForPermanentGift() {
        AccountPurseDO account = account(1L, 0L, 0L, null, List.of());
        when(accountPurseDAO.selectOne(any())).thenReturn(account);
        when(accountPurseDAO.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(AccountPurseDO.class));
        when(accountPurseDAO.update(any(LambdaUpdateWrapper.class))).thenReturn(1);
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(1L);
        query.setAccountType(PurseEnum.User.SUPPLIER);
        query.setPurseType(PurseEnum.Type.GOODS_SEAT);

        accountPurseRepository.addAccountPurseAmount(query, Money.of(20L), true,
                PurseEnum.Type.GOODS_SEAT, term(PurseEnum.TermType.GIFT, null, 20L));

        LambdaUpdateWrapper<AccountPurseDO> wrapper = captureUpdateWrapper();
        assertFalse(wrapper.getSqlSet().contains("term_amount=term_amount + 20"));
        PurseExt ext = captureExtEntity();
        assertEquals(1, ext.getExpireTimes().size());
        assertNull(ext.getExpireTimes().get(0).getTime());
        assertEquals(Money.of(20L), ext.getExpireTimes().get(0).getAmount());
    }

    @Test
    @DisplayName("扣减永久赠送: 只减总额, 不扣限时额度")
    void shouldNotDecreaseTermAmountForPermanentGiftOnDeduction() {
        AccountPurseDO account = account(1L, 5L, 0L, null, List.of(
                term(PurseEnum.TermType.GIFT, null, 5L)));
        when(accountPurseDAO.selectOne(any())).thenReturn(account);
        when(accountPurseDAO.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(AccountPurseDO.class));
        when(accountPurseDAO.update(any(LambdaUpdateWrapper.class))).thenReturn(1);
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(1L);
        query.setAccountType(PurseEnum.User.SUPPLIER);
        query.setPurseType(PurseEnum.Type.GOODS_SEAT);

        int rows = accountPurseRepository.subAccountPurseAmount(query, Money.of(2L), true,
                PurseEnum.Type.GOODS_SEAT);

        assertEquals(1, rows);
        LambdaUpdateWrapper<AccountPurseDO> wrapper = captureUpdateWrapper();
        assertFalse(wrapper.getSqlSet().contains("term_amount - 2"));
        PurseExt ext = captureExtEntity();
        assertEquals(Money.of(3L), ext.getExpireTimes().get(0).getAmount());
    }

    private AccountPurseDO account(Long id, long amount, long termAmount, LocalDateTime expireTime,
                                   List<TermAmountVO> terms) {
        AccountPurseDO account = new AccountPurseDO();
        account.setId(id);
        account.setAmount(Money.of(amount));
        account.setTermAmount(Money.of(termAmount));
        account.setExpireTime(expireTime);
        PurseExt ext = new PurseExt();
        ext.setExpireTimes(new ArrayList<>(terms));
        account.setExt(ext);
        return account;
    }

    private TermAmountVO term(PurseEnum.TermType type, LocalDateTime time, long amount) {
        TermAmountVO term = new TermAmountVO();
        term.setType(type);
        term.setTime(time);
        term.setAmount(Money.of(amount));
        term.setTotalAmount(Money.of(amount));
        return term;
    }

    private LambdaUpdateWrapper<AccountPurseDO> captureUpdateWrapper() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Wrapper<AccountPurseDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(accountPurseDAO).update(captor.capture());
        return (LambdaUpdateWrapper<AccountPurseDO>) captor.getValue();
    }

    private PurseExt captureExt(LambdaUpdateWrapper<AccountPurseDO> wrapper) {
        return wrapper.getParamNameValuePairs().values().stream()
                .filter(PurseExt.class::isInstance)
                .map(PurseExt.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private PurseExt captureExtEntity() {
        ArgumentCaptor<AccountPurseDO> captor = ArgumentCaptor.forClass(AccountPurseDO.class);
        verify(accountPurseDAO).update(captor.capture(), any(LambdaUpdateWrapper.class));
        return captor.getValue().getExt();
    }
}
