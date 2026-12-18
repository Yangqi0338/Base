package com.newzkl.platform.base.common.ddd.infrastructure.rpc.facade;

import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReferenceBeanPostProcessor;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link RpcReference} 缺 provider 降级链路集成测试
 *
 * <p>真实 Spring 容器, 容器内无 provider bean: required=false (默认) 调用期静默降级为类型基准值
 * (对象→null / boolean→false / 数值→0 / void→空), 不抛异常; required=true 仍抛
 * {@link NoSuchBeanDefinitionException}</p>
 *
 * @author noah
 */
class RpcReferenceDegradeTest {

    @Test
    @DisplayName("required=false 且容器无 provider: 调用静默降级为类型基准值, 不抛异常")
    void missingProviderDegradesToTypeDefaultsWhenNotRequired() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, OptionalConsumer.class)) {
            OptionalConsumer consumer = ctx.getBean(OptionalConsumer.class);

            assertDoesNotThrow(() -> {
                assertNull(consumer.degradableFacade.query(degradeReq()), "对象返回值应降级为 null");
                assertFalse(consumer.degradableFacade.flag(degradeReq()), "boolean 应降级为 false");
                assertEquals(0, consumer.degradableFacade.count(degradeReq()), "int 应降级为 0");
                consumer.degradableFacade.fire(degradeReq());
            });
        }
    }

    @Test
    @DisplayName("required=true 且容器无 provider: 抛 NoSuchBeanDefinitionException")
    void missingProviderThrowsWhenRequired() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, MandatoryConsumer.class)) {
            MandatoryConsumer consumer = ctx.getBean(MandatoryConsumer.class);

            assertThrows(NoSuchBeanDefinitionException.class,
                    () -> consumer.mandatoryFacade.query(degradeReq()));
        }
    }

    /**
     * 构建合规入参
     *
     * @return 已填必填字段的入参
     */
    private static DegradeReq degradeReq() {
        DegradeReq req = new DegradeReq();
        req.setText("hi");
        return req;
    }

    /**
     * 合规 facade (容器内无 provider)
     */
    public interface DegradeFacade {

        /**
         * 查询
         */
        DegradeRes query(DegradeReq req);

        /**
         * 标记
         */
        boolean flag(DegradeReq req);

        /**
         * 计数
         */
        int count(DegradeReq req);

        /**
         * 无返回动作
         */
        void fire(DegradeReq req);
    }

    /**
     * 测试入参
     */
    @Data
    public static class DegradeReq implements Serializable {

        /**
         * 文本
         */
        @NotNull(message = "文本不能为空")
        private String text;
    }

    /**
     * 测试出参
     */
    @Data
    public static class DegradeRes implements Serializable {

        /**
         * 文本
         */
        private String text;
    }

    /**
     * required=false (默认) consumer
     */
    public static class OptionalConsumer {

        @RpcReference
        private DegradeFacade degradableFacade;
    }

    /**
     * required=true consumer
     */
    public static class MandatoryConsumer {

        @RpcReference(required = true)
        private DegradeFacade mandatoryFacade;
    }
}
