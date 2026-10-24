package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.refund;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.order.infrastructure.dao.refund.RefundDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.RefundDO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.vo.RefundExt;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 售后仓储 state_time 写入测试
 *
 * <p>售后两个超时 job 按 {@code state_time < now - N 天} 捞单, 历史上全仓无写入点导致 job 空转;
 * 本测试锁定建单与每次状态流转都刷新 state_time。纯 JUnit 5 + Mockito, 不连库</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后仓储: state_time 写入")
class RefundRepositoryStateTimeTest {

    @Mock
    private RefundDAO refundDAO;

    @InjectMocks
    private RefundRepositoryImpl refundRepository;

    @BeforeEach
    void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(RefundExt.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), RefundDO.class);
    }

    @Test
    @DisplayName("新建售后单: 预分配主键并写 state_time")
    void refundSaveShouldFillStateTimeAndId() {
        RefundDTO refund = new RefundDTO();
        refund.setRefundState(RefundEnum.State.CHANNEL_WAIT);

        Long refundId = refundRepository.refundSave(refund);

        ArgumentCaptor<RefundDO> captor = ArgumentCaptor.forClass(RefundDO.class);
        verify(refundDAO).insert(captor.capture());
        assertNotNull(refundId);
        assertEquals(refundId, captor.getValue().getId());
        assertNotNull(captor.getValue().getStateTime());
    }

    @Test
    @DisplayName("新建售后单: 调用方显式 state_time 不覆盖")
    void refundSaveShouldKeepExplicitStateTime() {
        LocalDateTime explicit = LocalDateTime.of(2026, 1, 1, 0, 0);
        RefundDTO refund = new RefundDTO();
        refund.setStateTime(explicit);

        refundRepository.refundSave(refund);

        ArgumentCaptor<RefundDO> captor = ArgumentCaptor.forClass(RefundDO.class);
        verify(refundDAO).insert(captor.capture());
        assertEquals(explicit, captor.getValue().getStateTime());
    }

    @Test
    @DisplayName("4 参 updateState: 未传 state_time 也刷新")
    void updateStateWithEditShouldSetStateTime() {
        when(refundDAO.getLw(any(RefundQuery.class))).thenCallRealMethod();
        when(refundDAO.update(any(Wrapper.class))).thenReturn(1);

        int rows = refundRepository.updateState(new RefundDTO(), 1L, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.MONEY_ING);

        assertEquals(1, rows);
        String sqlSet = capturedSqlSet();
        assertTrue(sqlSet.contains("state_time"), "set 段缺 state_time: " + sqlSet);
        assertTrue(sqlSet.contains("refund_state"), "set 段缺 refund_state: " + sqlSet);
    }

    @Test
    @DisplayName("2 参 updateState: 刷新 state_time, 不再把售后状态写进 from_order_state")
    void updateStateShouldSetStateTimeAndKeepFromOrderState() {
        when(refundDAO.getLw(any(RefundQuery.class))).thenCallRealMethod();
        when(refundDAO.update(any(Wrapper.class))).thenReturn(1);

        refundRepository.updateState(1L, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.PLATFORM_ING);

        String sqlSet = capturedSqlSet();
        assertTrue(sqlSet.contains("state_time"), "set 段缺 state_time: " + sqlSet);
        assertFalse(sqlSet.contains("from_order_state"), "不应改 from_order_state: " + sqlSet);
    }

    @Test
    @DisplayName("整行更新且状态变化: 刷新 state_time")
    void refundUpdateWithStateChangeShouldRefreshStateTime() {
        RefundDO current = new RefundDO();
        current.setId(1L);
        current.setRefundState(RefundEnum.State.FREIGHT_WAIT);
        when(refundDAO.selectById(1L)).thenReturn(current);
        when(refundDAO.getLw(any(RefundQuery.class))).thenCallRealMethod();
        when(refundDAO.update(any(RefundDO.class), any(Wrapper.class))).thenReturn(1);

        RefundDTO refund = new RefundDTO();
        refund.setId(1L);
        refund.setRefundState(RefundEnum.State.RECEIVE_WAIT);
        refundRepository.refundUpdate(refund);

        ArgumentCaptor<RefundDO> captor = ArgumentCaptor.forClass(RefundDO.class);
        verify(refundDAO).update(captor.capture(), any(Wrapper.class));
        assertNotNull(captor.getValue().getStateTime());
    }

    @Test
    @DisplayName("仅回写三方退款单号: 状态为空时整行更新, 不走状态机")
    void refundUpdateWithOutRefundIdOnlyShouldKeepStateNull() {
        RefundDO current = new RefundDO();
        current.setId(1L);
        current.setRefundState(RefundEnum.State.MONEY_ING);
        when(refundDAO.selectById(1L)).thenReturn(current);
        when(refundDAO.updateById(any(RefundDO.class))).thenReturn(1);

        RefundDTO refund = new RefundDTO();
        refund.setId(1L);
        refund.setOutRefundId("HF-1");
        refundRepository.refundUpdate(refund);

        ArgumentCaptor<RefundDO> captor = ArgumentCaptor.forClass(RefundDO.class);
        verify(refundDAO).updateById(captor.capture());
        assertEquals("HF-1", captor.getValue().getOutRefundId());
        assertNull(captor.getValue().getRefundState());
    }

    /**
     * 取单参 update wrapper 的 set 段
     *
     * @return set SQL 片段
     */
    @SuppressWarnings("unchecked")
    private String capturedSqlSet() {
        ArgumentCaptor<Wrapper<RefundDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(refundDAO).update(captor.capture());
        return ((LambdaUpdateWrapper<RefundDO>) captor.getValue()).getSqlSet();
    }
}
