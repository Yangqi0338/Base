package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

import com.dtflys.forest.annotation.*;
import org.springframework.stereotype.Component;

/**
 * 蜂鸟 AI HTTP 接口（Forest 声明式，零 RestClient / 零 Map 魔法值）
 *
 * <p>API: https://api.fengniaoai.com
 * <p>认证: Project-Id + Api-Key header（通过 Forest @BaseRequest 注入）</p>
 *
 * @author KC
 */
@ForestClient
@Component
@BaseRequest(
        baseURL = "${platform.ai.fengniao.base-url:https://api.fengniaoai.com}",
        headers = {
                "Content-Type: application/json",
                "Project-Id: ${platform.ai.fengniao.project-id:}",
                "Api-Key: ${platform.ai.fengniao.api-key:}"
        }
)
interface FengniaoApi {

    // ==================== 图片 ====================

    /** 文生图 */
    @Post("/api/v1/img/generate")
    FengniaoRes.ApiResponse<FengniaoRes.ImageResult> imageGenerate(@JSONBody FengniaoReq.ImageGenerate req);

    /** 参考图改图（换背景/场景/白底） */
    @Post("/api/v1/img/transform")
    FengniaoRes.ApiResponse<FengniaoRes.ImageResult> imageTransform(@JSONBody FengniaoReq.ImageTransform req);

    /** 抠图去背景 */
    @Post("/api/v1/img/cutout")
    FengniaoRes.ApiResponse<FengniaoRes.ImageResult> imageCutout(@JSONBody FengniaoReq.ImageCutout req);

    /** 2K/4K 高清增强 */
    @Post("/api/v1/img/enhance")
    FengniaoRes.ApiResponse<FengniaoRes.ImageResult> imageEnhance(@JSONBody FengniaoReq.ImageEnhance req);

    // ==================== 视频 ====================

    /** 创建视频翻译任务（异步） */
    @Post("/api/v1/video/translate/create")
    FengniaoRes.ApiResponse<FengniaoRes.VideoTranslateCreateResult> videoTranslateCreate(@JSONBody FengniaoReq.VideoTranslateCreate req);

    /** 查询视频翻译任务状态 */
    @Post("/api/v1/video/translate/query")
    FengniaoRes.ApiResponse<FengniaoRes.VideoTranslateQueryResult> videoTranslateQuery(@JSONBody FengniaoReq.VideoTranslateQuery req);

    // ==================== 商品 ====================

    /** 商品链接采集（1688/淘宝/Amazon） */
    @Post("/api/v1/product/scrape")
    FengniaoRes.ApiResponse<FengniaoRes.ProductScrapeResult> productScrape(@JSONBody FengniaoReq.ProductScrape req);

    // ==================== 账户 ====================

    /** 查询剩余点数 */
    @Post("/api/v1/user/available/petrolpak")
    FengniaoRes.ApiResponse<FengniaoRes.BalanceResult> balance();
}