package com.newzkl.platform.base.biz.ai.infrastructure.support;

/**
 * 七牛云图片处理（主图向量化前的尺寸压缩）
 *
 * <p>多模态模型按图片分辨率消耗 token，故统一按长边等比压缩，原图更小则不放大；
 * 不改变图片格式，避免透明图转码带来的语义损失</p>
 *
 * <p>处理参数只用合法 URI 字符：形如 {@code thumbnail/448x448>} 的写法含 {@code >}，
 * 在 Java 侧构建请求地址时会因非法字符失败，故改用等价的模式参数</p>
 *
 * @author KC
 */
public final class QiniuImageSupport {

    /**
     * 压缩处理参数（限定长边等比缩放到 448 像素，原图更小不放大）
     */
    private static final String COMPRESS_SPEC = "imageView2/3/w/448/h/448";

    private QiniuImageSupport() {
    }

    /**
     * 生成向量化用的图片地址（附加压缩处理参数）
     *
     * <p>仅用于生成向量，对外展示仍使用原始地址
     * <p>地址已带查询参数时用追加方式拼接；私有空间的签名地址不在适用范围
     *
     * @param imageUrl 原始图片地址（可为空）
     * @return 附加压缩参数的地址，空地址原样返回
     */
    public static String embeddingUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return imageUrl;
        }
        return imageUrl + (imageUrl.contains("?") ? "&" : "?") + COMPRESS_SPEC;
    }
}