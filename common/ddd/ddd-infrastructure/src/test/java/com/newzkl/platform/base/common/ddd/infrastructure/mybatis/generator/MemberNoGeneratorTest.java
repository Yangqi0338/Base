package com.newzkl.platform.base.common.ddd.infrastructure.mybatis.generator;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.Generator;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao.IdGeneratorMapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.IdGeneratorDO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import java.util.Map;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;
import java.util.List;

import static com.newzkl.platform.base.common.core.utils.generator.BusinessType.MEMBER_NO;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberNoGeneratorTest {
    private final IdGeneratorMapper mapper = mock(IdGeneratorMapper.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final TransactionStatus transaction = mock(TransactionStatus.class);
    private final IdGeneratorDO row = new IdGeneratorDO();
    private Generator previous;

    @SuppressWarnings("unchecked")
    private Map<BusinessType, Generator> registry() {
        return (Map<BusinessType, Generator>) ReflectionTestUtils.getField(BusinessCodeUtil.class, "SEQUENCE_MAP");
    }

    @BeforeEach
    void setUp() {
        previous = registry().remove(MEMBER_NO);
        if (TableInfoHelper.getTableInfo(IdGeneratorDO.class) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), IdGeneratorDO.class);
        }
        when(manager.getTransaction(any())).thenAnswer(call -> {
            TransactionDefinition definition = call.getArgument(0);
            assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getPropagationBehavior());
            return transaction;
        });
        row.setCurrentValue(0L);
        when(mapper.selectOne(any())).thenReturn(row);
        when(mapper.update(isNull(), any())).thenAnswer(call -> {
            LambdaUpdateWrapper<?> update = call.getArgument(1);
            if (update.getSqlSet().startsWith("used_count")) {
                return 1;
            }
            long step = Long.parseLong(update.getSqlSet().split(",")[0].split("\\+ ")[1]);
            update.getSqlSegment();
            assertTrue(update.getParamNameValuePairs().containsValue("MEMBER_NO"));
            if (row.getCurrentValue() >= 23_488_103L + (1L << 30)) {
                return 0;
            }
            row.setCurrentValue(row.getCurrentValue() + step);
            return 1;
        });
    }

    @AfterEach
    void restoreRegistry() {
        registry().remove(MEMBER_NO);
        BusinessCodeUtil.addSequence(MEMBER_NO, previous);
    }

    private Generator register() {
        var registrar = new SegmentIdGenerator.Registrar(mapper, manager);
        ReflectionTestUtils.setField(registrar, "step", 1000);
        registrar.register();
        return BusinessCodeUtil.getSequence(MEMBER_NO);
    }

    @Test
    void memberNoRequiresDatabaseRegistration() {
        assertTrue(MEMBER_NO.isDbSegment());
        assertNull(MEMBER_NO.getGenerator());
        assertThrows(PlatformException.class, () -> BusinessCodeUtil.generate(MEMBER_NO));
    }

    @Test
    void instancesConsumeDifferentSegmentsAcrossBoundary() {
        register();
        assertEquals("U37PN9", BusinessCodeUtil.generate(MEMBER_NO));
        assertEquals(1000L, row.getCurrentValue());
        row.setCurrentValue(23_488_102L);
        register();
        assertEquals("U4ZQAF", BusinessCodeUtil.generate(MEMBER_NO));
        assertEquals("237PN9", BusinessCodeUtil.getSequence(MEMBER_NO).nextUUID());
        assertEquals("UH6NN3S", BusinessCodeUtil.generate(MEMBER_NO, 1));
        verify(manager, times(2)).commit(transaction);
        verify(mapper, times(2)).update(isNull(), any());
    }

    @Test
    void exhaustionRollsBackWithoutWrapping() {
        register();
        row.setCurrentValue(23_488_103L + (1L << 30) - 1);
        assertEquals("UJXQR8Q", BusinessCodeUtil.generate(MEMBER_NO));
        assertThrows(PlatformException.class, () -> BusinessCodeUtil.generate(MEMBER_NO));
        verify(manager).commit(transaction);
        verify(manager).rollback(transaction);
    }

    @Test
    void failedUpdateCannotReusePreviousNumber() {
        register();
        doReturn(0).when(mapper).update(isNull(), any());
        assertThrows(PlatformException.class, () -> BusinessCodeUtil.generate(MEMBER_NO));
        verify(manager).rollback(transaction);
    }
    @Test
    void scheduledRefreshReusesSegments() {
        var registrar = new SegmentIdGenerator.Registrar(mapper, manager);
        ReflectionTestUtils.setField(registrar, "step", 2);
        registrar.register();
        registrar.refresh();
        assertEquals(4L, row.getCurrentValue());
        registrar.refresh();
        assertEquals(4L, row.getCurrentValue());
        assertEquals("U37PN9", BusinessCodeUtil.generate(MEMBER_NO));
        BusinessCodeUtil.generate(MEMBER_NO);
        assertEquals(3L, BusinessCodeUtil.getSequence(MEMBER_NO).nextId(null));
        registrar.refresh();
        assertEquals(6L, row.getCurrentValue());
        verify(mapper, times(4)).update(isNull(), any());
    }

    @Test
    void parallelConsumersNeverReceiveTheSameSequence() {
        Generator generator = register();
        long distinct = java.util.stream.IntStream.range(0, 2500).parallel()
                .mapToObj(i -> generator.nextId(null)).distinct().count();
        assertEquals(2500L, distinct);
        assertEquals(3000L, row.getCurrentValue());
    }
    @Test
    void dictionaryControlsRoutingAndRegularNumbersExcludeReservedValues() {
        MemberNoConfig config = new MemberNoConfig();
        config.setEnabled(true);
        config.setProbability(0);
        var rule = new MemberNoConfig.Rule();
        rule.setType(MemberNoConfig.Type.CUSTOM);
        rule.setName("指定号码");
        rule.setWeight(1);
        rule.setEnabled(true);
        rule.setValues(List.of("37PN9"));
        config.setRules(List.of(rule));
        MemberNoGenerator generator = new MemberNoGenerator(mapper, manager, 1000);
        generator.refreshRules(config, List::copyOf, 10);
        assertNotEquals("37PN9", generator.nextUUID());
        config.setProbability(100);
        generator.refreshRules(config, List::copyOf, 10);
        assertEquals("37PN9", generator.nextUUID());
        assertNotEquals("37PN9", generator.nextUUID());
    }

    @Test
    void buildsAllFiveTypesAndSkipsRulesWithoutStock() {
        var config = new MemberNoConfig();
        config.setEnabled(true);
        config.setProbability(100);
        config.setRules(java.util.Arrays.stream(MemberNoConfig.Type.values()).map(type -> {
            var rule = new MemberNoConfig.Rule();
            rule.setType(type);
            rule.setName(type.name());
            rule.setEnabled(true);
            rule.setWeight(10);
            rule.setValues(switch (type) {
                case SUFFIX -> List.of("K88");
                case CUSTOM -> List.of("8K3M2");
                default -> List.of();
            });
            return rule;
        }).toList());
        var generator = new MemberNoGenerator(mapper, manager, 10);
        var candidates = new java.util.HashSet<String>();
        generator.refreshRules(config, numbers -> {
            candidates.addAll(numbers.stream().limit(100).toList());
            return numbers;
        }, 100);
        assertTrue(candidates.containsAll(List.of("U23456", "U88888", "UABCDE", "U8K3M2")));
        assertTrue(candidates.stream().anyMatch(no -> no.endsWith("K88")));
        int count = candidates.size();
        for (int i = 0; i < count; i++) {
            assertTrue(candidates.remove("U" + generator.nextUUID()));
        }
        assertEquals("37PN9", generator.nextUUID());
    }

    @Test
    void cachedFiveDigitStockIsNotIssuedAfterUpgrade() {
        row.setCurrentValue(23_488_102L);
        var config = new MemberNoConfig();
        config.setEnabled(true);
        config.setProbability(100);
        var rule = new MemberNoConfig.Rule();
        rule.setName("指定");
        rule.setEnabled(true);
        rule.setWeight(1);
        rule.setType(MemberNoConfig.Type.CUSTOM);
        rule.setValues(List.of("88888", "888888"));
        config.setRules(List.of(rule));
        var generator = new MemberNoGenerator(mapper, manager, 10);
        generator.refreshRules(config, List::copyOf, 10);
        assertEquals(23_488_103L, generator.nextId(null));
        assertEquals(6, generator.nextUUID().length());
        generator.refreshRules(config, List::copyOf, 10);
        assertEquals("888888", generator.nextUUID());
    }

    @Test
    void repairCanInvalidateQueuedPrettyAndOrdinaryNumbers() {
        var config = new MemberNoConfig();
        config.setEnabled(true);
        config.setProbability(100);
        var rule = new MemberNoConfig.Rule();
        rule.setType(MemberNoConfig.Type.CUSTOM);
        rule.setName("指定号码");
        rule.setEnabled(true);
        rule.setWeight(1);
        rule.setValues(List.of("88888"));
        config.setRules(List.of(rule));
        var stock = mock(com.newzkl.platform.base.common.ddd.model.vo.MemberNoStock.class);
        when(stock.available(any())).thenReturn(List.of("U88888"));
        when(stock.tryTake(anyString())).thenReturn(false, false, true);
        var generator = new MemberNoGenerator(mapper, manager, 10);
        generator.refreshRules(config, stock, 10);
        String issued = generator.nextUUID();
        verify(stock).tryTake("U88888");
        verify(stock).tryTake("U37PN9");
        verify(stock).tryTake("U" + issued);
        assertNotEquals("37PN9", issued);
        assertNotEquals("88888", issued);
    }
}
