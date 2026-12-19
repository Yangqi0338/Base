package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 门店支付统计累计仓储测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店累计支付统计仓储")
class StoreRepositoryImplPayStatsTest {

    @Mock
    private StoreDAO storeDAO;

    @InjectMocks
    private StoreRepositoryImpl storeRepository;

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(StoreExtInfo.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), StoreDO.class);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    @DisplayName("按门店原子累加订单数与营业额")
    void increasePayStats_shouldUpdateOrderCountAndRoundedCentAmount() {
        storeRepository.increasePayStats(7L, Money.of("12.34"));

        ArgumentCaptor<Wrapper<StoreDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(storeDAO).update(isNull(), captor.capture());
        LambdaUpdateWrapper<StoreDO> wrapper = (LambdaUpdateWrapper<StoreDO>) captor.getValue();
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet != null && sqlSet.contains("total_pay_order_count"), "应累加订单数，实际: " + sqlSet);
        assertTrue(sqlSet != null && sqlSet.contains("total_pay_amount"), "应累加营业额，实际: " + sqlSet);
        assertTrue(sqlSet != null && sqlSet.contains("1234"), "营业额应按分累加，实际: " + sqlSet);
    }

    @Test
    @DisplayName("门店ID为空时不更新")
    void increasePayStats_shouldSkipWhenStoreIdMissing() {
        storeRepository.increasePayStats(null, Money.of("1.00"));

        verify(storeDAO, never()).update(any(), any());
    }
}
