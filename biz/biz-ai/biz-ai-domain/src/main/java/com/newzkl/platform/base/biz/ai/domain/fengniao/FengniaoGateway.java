package com.newzkl.platform.base.biz.ai.domain.fengniao;

/**
 * 蜂鸟 AI 网关 SPI（生图/改图/抠图/视频翻译/商品采集）
 * <p>
 * API: https://api.fengniaoai.com
 * 认证: Project-Id + Api-Key header
 *
 * @author KC
 */
public interface FengniaoGateway {

    /**
     * 文生图
     *
     * @param prompt   提示词
     * @param ratio    比例（1:1 / 3:4 / 4:3 / 9:16 / 16:9）
     * @param model    模型（tpro-1k / tpro-2k / pro-1k / pro-2k / pro-4k，null 则用默认）
     * @return 图片 URL
     */
    String generateImage(String prompt, String ratio, String model);

    /**
     * 参考图改图（换背景/场景/白底）
     *
     * @param imageUrl 原图 URL
     * @param prompt   改图提示词（保留什么、改变什么）
     * @param ratio    比例（original = 保持原图）
     * @return 改图后 URL
     */
    String transformImage(String imageUrl, String prompt, String ratio);

    /**
     * 抠图去背景
     *
     * @param imageUrl 原图 URL
     * @return 透明底图片 URL
     */
    String cutoutImage(String imageUrl);

    /**
     * 高清增强（2K/4K）
     *
     * @param imageUrl   原图 URL
     * @param resolution 分辨率（2k / 4k）
     * @return 高清图片 URL
     */
    String enhanceImage(String imageUrl, String resolution);

    /**
     * 创建视频翻译任务（异步）
     *
     * @param videoUrl    视频 URL
     * @param sourceLang  源语言
     * @param targetLang  目标语言
     * @return 任务 ID
     */
    String createVideoTranslate(String videoUrl, String sourceLang, String targetLang);

    /**
     * 查询视频翻译任务状态
     *
     * @param taskId 任务 ID
     * @return 状态 JSON（status + video_url 等）
     */
    String queryVideoTranslate(String taskId);

    /**
     * 商品链接采集（1688/淘宝/Amazon）
     *
     * @param url 商品详情页 URL
     * @return 采集结果 JSON（product.json 内容）
     */
    String scrapeProduct(String url);

    /**
     * 查询剩余点数
     */
    long getBalance();
}
