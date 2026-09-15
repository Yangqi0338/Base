package com.newzkl.platform.base.common.core.ai.gateway;

/**
 * AI 生图网关 SPI（占位，后续实现）
 *
 * @author KC
 */
public interface AiImageGateway {

    /**
     * 文生图
     *
     * @param prompt 提示词
     * @param model  模型名（可选）
     * @return 图片 URL 或 base64
     */
    String generate(String prompt, String model);

    /**
     * 图生图
     *
     * @param prompt 提示词
     * @param imageUrl 原图 URL
     * @param model  模型名（可选）
     * @return 图片 URL 或 base64
     */
    String edit(String prompt, String imageUrl, String model);
}
