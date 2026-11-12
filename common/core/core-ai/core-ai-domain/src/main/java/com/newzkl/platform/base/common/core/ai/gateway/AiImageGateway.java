package com.newzkl.platform.base.common.core.ai.gateway;

/**
 * AI 生图网关 SPI
 *
 * <p>只负责调用图片供应商并返回图片地址; 转存、尺寸与替代文本由业务层处理
 *
 * @author KC
 */
public interface AiImageGateway {

    /**
     * 文生图
     *
     * @param prompt 提示词
     * @param model  模型名（为空时用配置默认值）
     * @param size   出图尺寸（宽x高，为空时用配置默认值）
     * @return 供应商图片 URL
     */
    String generate(String prompt, String model, String size);

    /**
     * 图生图
     *
     * @param prompt   提示词
     * @param imageUrl 原图 URL
     * @param model    模型名（为空时用配置默认值）
     * @param size     出图尺寸（宽x高，为空时用配置默认值）
     * @return 供应商图片 URL
     */
    String edit(String prompt, String imageUrl, String model, String size);

    /**
     * 文生图（使用配置默认尺寸）
     *
     * @param prompt 提示词
     * @param model  模型名
     * @return 供应商图片 URL
     */
    default String generate(String prompt, String model) {
        return generate(prompt, model, null);
    }

    /**
     * 图生图（使用配置默认尺寸）
     *
     * @param prompt   提示词
     * @param imageUrl 原图 URL
     * @param model    模型名
     * @return 供应商图片 URL
     */
    default String edit(String prompt, String imageUrl, String model) {
        return edit(prompt, imageUrl, model, null);
    }
}
