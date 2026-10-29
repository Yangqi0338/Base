package com.newzkl.platform.base.biz.finance.domain.pay.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.OrderPayRepository;
import com.newzkl.platform.base.biz.finance.domain.config.PaymentProperties;
import com.newzkl.platform.base.biz.finance.model.assembler.PaymentAssembler;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PaymentDomainImpl} 支付单取消时刻预写测试
 *
 * <p>锁定「下单时一次算定 cancel_time」这一不变量: 该值是超时关单与支付凭证有效期的
 * 共同基准, 若落库时漏写或算错, 支付单将永不关闭 (NULL 不命中 {@code cancel_time <= now}),
 * 凭证过期校验也会失去依据。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付单取消时刻预写")
class PaymentDomainImplCancelTimeTest {

    @Mock
    private OrderPayRepository orderPayRepository;

    @Mock
    private PaymentAssembler assembler;

    private PaymentProperties paymentProperties;

    private PaymentDomainImpl paymentDomain;

    @BeforeEach
    void setUp() {
        paymentProperties = new PaymentProperties();
        paymentDomain = new PaymentDomainImpl(orderPayRepository, assembler, paymentProperties);
    }

    @Test
    @DisplayName("按配置 TTL 预写取消时刻: 默认 60 分钟")
    void writeCancelTimeByConfiguredMinutes() {
        when(assembler.req2VO(any(OrderPayReq.class))).thenReturn(paymentVO());
        when(orderPayRepository.saveOrderPayRecord(any(), isNull())).thenReturn("T001");

        LocalDateTime before = LocalDateTime.now();
        paymentDomain.saveOrderPayRecord(req(), null);
        LocalDateTime after = LocalDateTime.now();

        PaymentVO saved = captureSaved();
        assertNotNull(saved.getCancelTime(), "取消时刻必须落库, 缺失会让支付单永不关闭");
        assertTrue(!saved.getCancelTime().isBefore(before.plusMinutes(60))
                        && !saved.getCancelTime().isAfter(after.plusMinutes(60)),
                "取消时刻应为创建时刻 + 60 分钟");
    }

    @Test
    @DisplayName("取消时长可配: 改为 15 分钟后取消时刻随之变化")
    void writeCancelTimeByCustomizedMinutes() {
        paymentProperties.setCancelMinutes(15L);
        when(assembler.req2VO(any(OrderPayReq.class))).thenReturn(paymentVO());
        when(orderPayRepository.saveOrderPayRecord(any(), isNull())).thenReturn("T001");

        LocalDateTime before = LocalDateTime.now();
        paymentDomain.saveOrderPayRecord(req(), null);
        LocalDateTime after = LocalDateTime.now();

        PaymentVO saved = captureSaved();
        assertTrue(!saved.getCancelTime().isBefore(before.plusMinutes(15))
                        && !saved.getCancelTime().isAfter(after.plusMinutes(15)),
                "取消时刻应跟随 Nacos 配置的 15 分钟");
    }

    @Test
    @DisplayName("脏配置兜底: 非正数取消时长回退 60 分钟, 不锁死支付单")
    void fallbackWhenMinutesNotPositive() {
        paymentProperties.setCancelMinutes(0L);
        when(assembler.req2VO(any(OrderPayReq.class))).thenReturn(paymentVO());
        when(orderPayRepository.saveOrderPayRecord(any(), isNull())).thenReturn("T001");

        LocalDateTime before = LocalDateTime.now();
        paymentDomain.saveOrderPayRecord(req(), null);
        LocalDateTime after = LocalDateTime.now();

        PaymentVO saved = captureSaved();
        long minutes = Duration.between(before, saved.getCancelTime()).toMinutes();
        assertTrue(minutes >= 59 && minutes <= 61, "配置非法时应回退默认 60 分钟, 实际 " + minutes);
        assertTrue(!after.plusMinutes(60).isBefore(saved.getCancelTime()));
    }

    private PaymentVO captureSaved() {
        ArgumentCaptor<PaymentVO> captor = ArgumentCaptor.forClass(PaymentVO.class);
        verify(orderPayRepository).saveOrderPayRecord(captor.capture(), isNull());
        return captor.getValue();
    }

    private OrderPayReq req() {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo("ORD001");
        req.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);
        return req;
    }

    private PaymentVO paymentVO() {
        PaymentVO vo = new PaymentVO();
        vo.setOrderNo("ORD001");
        vo.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);
        return vo;
    }
}
