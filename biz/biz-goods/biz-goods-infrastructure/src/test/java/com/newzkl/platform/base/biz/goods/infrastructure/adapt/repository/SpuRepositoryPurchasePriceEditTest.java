package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuRepositoryImpl#spuPurchasePriceEdit} 采购价条件更新测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 采购价条件更新")
class SpuRepositoryPurchasePriceEditTest {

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
    @DisplayName("仅 SELECTION 且状态命中时更新采购价与 expand")
    void shouldUpdateSalePriceWithStateAndChannelTypeCondition() {
        SpuDTO update = new SpuDTO();
        update.setId(SPU_ID);
        update.setSalePrice(Money.of(12000));
        update.setMaxProfit(Money.of(10000));
        SpuExpandVO expand = new SpuExpandVO();
        expand.setAccountName("supplier-A");
        expand.setSalePriceBegan(Money.of(12000));
        expand.setSalePriceEnd(Money.of(30000));
        update.setExpand(expand);
        when(spuDAO.update(any(), any())).thenReturn(1);

        spuRepository.spuPurchasePriceEdit(update,
                List.of(SpuEnum.State.PLATFORM_DOWN, SpuEnum.State.DOWN));

        ArgumentCaptor<SpuDO> entityCaptor = ArgumentCaptor.forClass(SpuDO.class);
        ArgumentCaptor<LambdaUpdateWrapper<SpuDO>> wrapperCaptor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(spuDAO).update(entityCaptor.capture(), wrapperCaptor.capture());

        SpuDO saved = entityCaptor.getValue();
        assertEquals(12000L, saved.getSalePrice().getCent());
        assertEquals("supplier-A", saved.getExpand().getAccountName());
        assertNull(wrapperCaptor.getValue().getSqlSet(), "maxProfit 不落库, 不应生成额外 SET 片段");
        assertThrows(NoSuchFieldException.class, () -> SpuDO.class.getDeclaredField("maxProfit"),
                "SpuDO 不应映射 max_profit, 否则实体更新会意外落库");

        LambdaUpdateWrapper<SpuDO> wrapper = wrapperCaptor.getValue();
        String where = wrapper.getCustomSqlSegment().toLowerCase();
        assertTrue(where.contains("channel_type"), "WHERE 应含商品类型条件, 实际: " + where);
        assertTrue(where.contains("state"), "WHERE 应含状态条件, 实际: " + where);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(SPU_ID), "WHERE 应绑定商品主键");
        assertTrue(wrapper.getParamNameValuePairs().containsValue(SpuEnum.ChannelType.SELECTION),
                "WHERE 应绑定 SELECTION");
        assertTrue(wrapper.getParamNameValuePairs().containsValue(SpuEnum.State.PLATFORM_DOWN),
                "WHERE 应绑定 PLATFORM_DOWN");
        assertTrue(wrapper.getParamNameValuePairs().containsValue(SpuEnum.State.DOWN),
                "WHERE 应绑定 DOWN");
    }
}
