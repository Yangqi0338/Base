package com.newzkl.platform.base.common.ddd.infrastructure.rpc.facade;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReferenceBeanPostProcessor;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link RpcReference} 注入链路集成测试
 *
 * <p>真实 Spring 容器 + {@link RpcReferenceBeanPostProcessor}: 验证调用期入参校验; facade 契约违规启动期只打 ERROR 日志, 不阻断启动</p>
 *
 * @author KC
 */
@ExtendWith(OutputCaptureExtension.class)
class RpcReferenceValidationTest {

    @Test
    void invalidArgRejectedBeforeReachingProvider() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, EchoProvider.class, EchoConsumer.class)) {
            EchoConsumer consumer = ctx.getBean(EchoConsumer.class);
            EchoReq valid = new EchoReq();
            valid.setText("hi");
            assertEquals("hi", consumer.echoFacade.echo(valid));
            assertThrows(BusinessException.class, () -> consumer.echoFacade.echo(new EchoReq()));
            assertEquals(1, ctx.getBean(EchoProvider.class).calls);
        }
    }

    @Test
    void nonCompliantContractLogsErrorWithoutBlockingStartup(CapturedOutput output) {
        assertDoesNotThrow(() -> new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, EchoProvider.class, PlainConsumer.class).close());
        assertDoesNotThrow(() -> new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, BadConsumer.class).close());
        assertTrue(output.getOut().contains("必须使用 @RpcReference 注入"));
        assertTrue(output.getOut().contains("byId#arg0"));
    }

    @Test
    void facadeFlagSetDuringCallAndClientCheckRelaxed() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, EchoProvider.class, EchoConsumer.class)) {
            EchoConsumer consumer = ctx.getBean(EchoConsumer.class);
            EchoProvider provider = ctx.getBean(EchoProvider.class);
            EchoReq req = new EchoReq();
            req.setText("hi");
            assertNull(SecurityContextHolder.get(TokenConstants.FACADE, Boolean.class));

            assertEquals("hi", consumer.echoFacade.echo(req));

            // provider 侧: 处于 facade 上下文, 无登录态时端标识放行回 null, 不再抛 NO_CLIENT
            assertEquals(Boolean.TRUE, provider.facadeDuring);
            assertNull(provider.clientDuring);
            // 调用返回后复原, 不污染同线程后续的真实用户请求
            assertNull(SecurityContextHolder.get(TokenConstants.FACADE, Boolean.class));
        }
    }

    @Test
    void facadeFlagRestoredWhenProviderThrows() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                RpcReferenceBeanPostProcessor.class, EchoProvider.class, EchoConsumer.class)) {
            EchoConsumer consumer = ctx.getBean(EchoConsumer.class);
            EchoReq req = new EchoReq();
            req.setText("boom");

            assertThrows(IllegalStateException.class, () -> consumer.echoFacade.echo(req));

            assertNull(SecurityContextHolder.get(TokenConstants.FACADE, Boolean.class));
        }
    }

    /**
     * 合规 facade
     */
    public interface EchoFacade {

        String echo(EchoReq req);
    }

    /**
     * 违规 facade
     */
    public interface BadFacade {

        String byId(Long id);
    }

    /**
     * 测试入参
     */
    @Data
    public static class EchoReq implements Serializable {

        /**
         * 回显文本
         */
        @NotNull(message = "文本不能为空")
        private String text;
    }

    /**
     * 合规 facade 本地 provider
     */
    public static class EchoProvider implements EchoFacade {

        private int calls;

        /**
         * 调用期间的 facade 标记, 供测试断言
         */
        private Boolean facadeDuring;

        /**
         * 调用期间解析出的端标识, 供测试断言
         */
        private AccountEnum.Client clientDuring;

        @Override
        public String echo(EchoReq req) {
            calls++;
            facadeDuring = SecurityContextHolder.get(TokenConstants.FACADE, Boolean.class);
            clientDuring = SecurityUtils.getClient();
            if ("boom".equals(req.getText())) {
                throw new IllegalStateException("boom");
            }
            return req.getText();
        }
    }

    /**
     * 正确注入的 consumer
     */
    public static class EchoConsumer {

        @RpcReference
        private EchoFacade echoFacade;
    }

    /**
     * 未标 {@link RpcReference} 的 consumer
     */
    public static class PlainConsumer {

        private EchoFacade echoFacade;
    }

    /**
     * 注入违规签名 facade 的 consumer
     */
    public static class BadConsumer {

        @RpcReference
        private BadFacade badFacade;
    }
}
