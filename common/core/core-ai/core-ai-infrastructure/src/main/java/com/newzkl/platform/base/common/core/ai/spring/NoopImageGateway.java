package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;

/**
 * 生图网关占位实现（生图走第三方 API，不走 Spring AI）
 *
 * <p>由 {@link AiAutoConfiguration#aiImageGateway} 手动装配，不要加 {@code @Component}。
 *
 * @author KC
 */
public class NoopImageGateway implements AiImageGateway {

    @Override
    public String generate(String prompt, String model) {
        throw new UnsupportedOperationException("生图走第三方 API（蜂鸟/硅基流动/可灵），不走 Spring AI。请在 biz-ai 层直接调用第三方 HTTP API。");
    }

    @Override
    public String edit(String prompt, String imageUrl, String model) {
        throw new UnsupportedOperationException("图编辑走第三方 API，不走 Spring AI。");
    }
}
