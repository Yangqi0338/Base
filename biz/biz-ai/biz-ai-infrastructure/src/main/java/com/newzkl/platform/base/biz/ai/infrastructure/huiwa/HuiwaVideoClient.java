package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import com.dtflys.forest.annotation.Backend;
import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.Body;
import com.dtflys.forest.annotation.ForestClient;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Header;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Redirection;
import com.dtflys.forest.http.ForestResponse;
import org.springframework.stereotype.Component;

/**
 * 绘蛙视频生成接口
 */
@ForestClient
@Component
@Backend("okhttp3")
@Redirection(false)
@BaseRequest(
        baseURL = "${platform.ai.video.transport.base-url:https://aigenvideo.market.alicloudapi.com}",
        headers = {
                "Authorization: APPCODE ${platform.ai.video.transport.app-code:}",
                "Content-Type: application/x-www-form-urlencoded"
        },
        connectTimeout = 15000,
        readTimeout = 60000,
        timeout = 90000,
        retryCount = 0,
        interceptor = HuiwaVideoTransportInterceptor.class
)
public interface HuiwaVideoClient {
    /**
     * 提交视频生成任务
     * @param nonce 防重放随机串
     * @param itemImages 商品图片列表
     * @param itemDescription 商品描述
     * @param ratio 视频比例
     * @param resolution 视频分辨率
     * @param duration 请求秒数
     * @param outputLanguage 输出语言
     * @param enableVoiceover 是否启用配音
     * @param enableSubtitle 是否启用字幕
     * @return 供应商提交响应
     */
    @Post(value = "/aliyun/marketplace/api/gen_video", retryCount = 0)
    ForestResponse<String> submitVideo(
            @Header("X-Ca-Nonce") String nonce,
            @Body("itemImages") String itemImages,
            @Body("itemDescription") String itemDescription,
            @Body("ratio") String ratio,
            @Body("resolution") String resolution,
            @Body("duration") String duration,
            @Body("outputLanguage") String outputLanguage,
            @Body("enableVoiceover") String enableVoiceover,
            @Body("enableSubtitle") String enableSubtitle);

    /**
     * 查询视频生成结果
     * @param nonce 防重放随机串
     * @param taskId 供应商任务号
     * @return 供应商结果响应
     */
    @Get(value = "/aliyun/marketplace/api/query_videos", retryCount = 0)
    ForestResponse<String> queryVideos(
            @Header("X-Ca-Nonce") String nonce,
            @Query("taskId") String taskId);
}
