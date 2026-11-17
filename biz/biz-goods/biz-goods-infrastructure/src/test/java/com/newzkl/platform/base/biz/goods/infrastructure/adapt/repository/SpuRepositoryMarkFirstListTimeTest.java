package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code SpuRepositoryImpl#markFirstListTime} 首次上架时间条件写入测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 首次上架时间条件写入")
class SpuRepositoryMarkFirstListTimeTest {
    private static final Long SPU_ID = 30001L;

    @Mock
    private SpuDAO spuDAO;

    @Mock
    private SkuDAO skuDAO;

    @InjectMocks
    private SpuRepositoryImpl spuRepository;

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SpuExpandVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, SpuDO.class);
    }

    @Test
    @DisplayName("仅在首次上架时间为空时写入, 已存在时不覆盖")
    void shouldOnlySetFirstListTimeWhenAbsent() {
        when(spuDAO.update(any(), any())).thenReturn(1);

        spuRepository.markFirstListTime(List.of(SPU_ID));

        ArgumentCaptor<LambdaUpdateWrapper<SpuDO>> wrapperCaptor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(spuDAO).update(any(), wrapperCaptor.capture());

        LambdaUpdateWrapper<SpuDO> wrapper = wrapperCaptor.getValue();
        String where = wrapper.getCustomSqlSegment().toLowerCase();
        assertTrue(where.contains("first_list_time"), "WHERE 应含首次上架时间条件, 实际: " + where);
        assertTrue(where.contains("is null"), "WHERE 应限定首次上架时间为空, 实际: " + where);
        assertTrue(wrapper.getSqlSet().toLowerCase().contains("first_list_time"),
                "SET 应写入首次上架时间, 实际: " + wrapper.getSqlSet());
        assertTrue(wrapper.getParamNameValuePairs().containsValue(SPU_ID), "WHERE 应绑定商品主键");
    }

    @Test
    @DisplayName("空商品集合不发起更新")
    void emptyIdsDoNotUpdate() {
        assertEquals(0, spuRepository.markFirstListTime(List.of()));
        verifyNoInteractions(spuDAO);
    }
}
