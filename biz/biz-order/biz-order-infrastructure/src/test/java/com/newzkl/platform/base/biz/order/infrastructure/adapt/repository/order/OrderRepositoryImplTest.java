package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.order;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderDO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderExt;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code OrderRepositoryImpl.markEvidence} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock OrderDAO 断言定点更新 SQL set 段, 不连数据库;
 * 其余构造依赖 (supplierApi 等) 与本动作无关, 注入 null 即可</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单仓储: 存证三字段回写单一动作")
class OrderRepositoryImplTest {

    @Mock
    private OrderDAO orderDAO;

    @InjectMocks
    private OrderRepositoryImpl orderRepository;

    @BeforeEach
    void initTableInfo() {
        // 非 Spring 环境下 lambda 缓存未初始化, 手动注册 DO 元数据供 getSqlSet 解析列名;
        // 复杂字段 (@JsonSerializable VO/Money) 在裸配置无生产侧自动装配, 显式注册 typehandler
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ShipVO.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(OrderExt.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), OrderDO.class);
    }

    @Test
    @DisplayName("markEvidence: 按主键定点回填 evidence_state/evidence_no/chain_tx_hash")
    void markEvidence_updatesThreeColumns() {
        stubGetLwReal();
        when(orderDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = orderRepository.markEvidence(88L, EvidenceStateEnum.SUCCESS,
                "CKC-20261007-kw9x2pq4f7r", "0x7ac2_f103");

        assertEquals(1, rows);
        assertSqlSetContains("evidence_state", "evidence_no", "chain_tx_hash");
        assertSqlWhereContains("id");
    }

    @Test
    @DisplayName("markEvidence: 伪存证 chainTxHash=null 显式置空 (wrapper set 不略过空值)")
    void markEvidence_nullChainTxHash_explicitSet() {
        stubGetLwReal();
        when(orderDAO.update(any(Wrapper.class))).thenReturn(1);

        orderRepository.markEvidence(88L, EvidenceStateEnum.SUCCESS, "CKC-20261007-kw9x2pq4f7r", null);

        assertSqlSetContains("chain_tx_hash");
    }

    @Test
    @DisplayName("markEvidence: 订单不存在返回 0 行更新, 不抛错 (重试语义由调用方承载)")
    void markEvidence_orderMissing_zeroRows() {
        stubGetLwReal();
        when(orderDAO.update(any(Wrapper.class))).thenReturn(0);

        assertEquals(0, orderRepository.markEvidence(999999L, EvidenceStateEnum.SUCCESS, "CKC-x", null));
    }

    @Test
    @DisplayName("batchUpdateOrderState: 转待收货回填 delivered_time, 不写 receive_time")
    void batchUpdateOrderState_waitReceive_setsDeliveredTime() {
        stubGetLwReal();
        when(orderDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = orderRepository.batchUpdateOrderState(List.of("O202610300000000001"),
                OrderEnum.State.WAIT_DELIVER, OrderEnum.State.WAIT_RECEIVE, null);

        assertEquals(1, rows);
        String sqlSet = captureSqlSet();
        assertTrue(sqlSet.contains("delivered_time"), "应回填发货完成时间, 实际: " + sqlSet);
        assertFalse(sqlSet.contains("receive_time"), "待收货不应写收货时间, 实际: " + sqlSet);
    }

    @Test
    @DisplayName("batchUpdateOrderState: 转已收货回填 receive_time, 不写 delivered_time")
    void batchUpdateOrderState_downReceive_setsReceiveTime() {
        stubGetLwReal();
        when(orderDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = orderRepository.batchUpdateOrderState(List.of("O202610300000000001"),
                OrderEnum.State.WAIT_RECEIVE, OrderEnum.State.DOWN_RECEIVE, null);

        assertEquals(1, rows);
        String sqlSet = captureSqlSet();
        assertTrue(sqlSet.contains("receive_time"), "应回填确认收货时间, 实际: " + sqlSet);
        assertFalse(sqlSet.contains("delivered_time"), "已收货不应重写发货完成时间, 实际: " + sqlSet);
    }

    /**
     * 让 DAO 的 getLw default 方法走真实实现 (组装 BaseLambdaQueryWrapper, orderIdList→id IN)
     */
    private void stubGetLwReal() {        when(orderDAO.getLw(any(OrderQuery.class))).thenCallRealMethod();
    }

    /**
     * 取 update wrapper 的 set 段
     *
     * @return SQL set 片段
     */
    @SuppressWarnings("unchecked")
    private String captureSqlSet() {
        ArgumentCaptor<Wrapper<OrderDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderDAO).update(captor.capture());
        return ((LambdaUpdateWrapper<OrderDO>) captor.getValue()).getSqlSet();
    }

    /**
     * 断言 update wrapper 的 set 段包含指定列
     */
    @SuppressWarnings("unchecked")
    private void assertSqlSetContains(String... columns) {
        ArgumentCaptor<Wrapper<OrderDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderDAO).update(captor.capture());
        String sqlSet = ((LambdaUpdateWrapper<OrderDO>) captor.getValue()).getSqlSet();
        for (String column : columns) {
            assertTrue(sqlSet.contains(column), "set 段缺列: " + column + " 实际: " + sqlSet);
        }
    }

    /**
     * 断言 update wrapper 的 where 段按主键过滤
     */
    private void assertSqlWhereContains(String column) {
        ArgumentCaptor<Wrapper<OrderDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderDAO).update(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains(column), "where 段缺列: " + column + " 实际: " + sqlSegment);
    }
}
