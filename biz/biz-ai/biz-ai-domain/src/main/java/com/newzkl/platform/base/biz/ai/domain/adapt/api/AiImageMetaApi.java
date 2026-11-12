package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;

/**
 * 图片元信息查询端口
 *
 * <p>生图发起前按图片地址取大小、格式与分辨率, 供按场景能力校验输入图</p>
 */
public interface AiImageMetaApi {

    /**
     * 查询图片元信息（跟随跳转）
     *
     * @param imageUrl 图片地址
     * @return 图片元信息, 取不到返回 null
     */
    default AiImageMeta query(String imageUrl) {
        return query(imageUrl, true);
    }

    /**
     * 查询图片元信息
     *
     * @param imageUrl        图片地址
     * @param followRedirects 是否跟随跳转; 图片设计传 false, 避免跳转到非公网地址
     * @return 图片元信息, 取不到返回 null
     */
    AiImageMeta query(String imageUrl, boolean followRedirects);
}