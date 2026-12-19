package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 门店查询条件测试
 */
@DisplayName("门店查询条件")
class StoreDAOTest {

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(StoreExtInfo.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "test"), StoreDO.class);
    }

    @Test
    @DisplayName("多账号渠道ID按IN过滤")
    void getLw_shouldFilterChannelIdsIn() {
        StoreQuery query = new StoreQuery();
        query.setChannelIdList(List.of(100L, 200L));

        BaseLambdaQueryWrapper<StoreDO> wrapper = mock(StoreDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(sql.contains("channel_id in"), "多账号渠道ID应使用 IN 过滤，实际: " + sql);
    }

    @Test
    @DisplayName("单值渠道ID兼容按等值过滤")
    void getLw_shouldFilterSingleChannelId() {
        StoreQuery query = new StoreQuery();
        query.setChannelId(100L);

        BaseLambdaQueryWrapper<StoreDO> wrapper = mock(StoreDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(sql.contains("channel_id"), "应按渠道商ID过滤，实际: " + sql);
        assertEquals(100L, query.getChannelId());
        assertEquals(List.of(100L), query.getChannelIdList());
    }

    @Test
    @DisplayName("按名称模糊与ID精确筛选")
    void getLw_shouldFilterNameAndIds() {
        StoreQuery query = new StoreQuery();
        query.setName("鹤乡");
        query.setIdList(List.of(1L, 44L));

        BaseLambdaQueryWrapper<StoreDO> wrapper = mock(StoreDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(sql.contains("name like"));
        assertTrue(sql.contains("id in"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("%鹤乡%"));
    }

    @Test
    @DisplayName("单值渠道ID兼容写入列表并可取首值")
    void setChannelId_shouldWrapIntoList() {
        StoreQuery query = new StoreQuery();
        query.setChannelId(100L);

        assertEquals(List.of(100L), query.getChannelIdList());
        assertEquals(100L, query.getChannelId());
    }
}
