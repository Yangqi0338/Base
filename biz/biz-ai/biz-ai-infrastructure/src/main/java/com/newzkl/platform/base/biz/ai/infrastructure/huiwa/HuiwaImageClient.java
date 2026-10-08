package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.Body;
import com.dtflys.forest.annotation.ForestClient;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Header;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;
import org.springframework.stereotype.Component;

/**
 * 绘蛙生图 HTTP 接口（Forest 声明式，零 RestClient 魔法字符串）
 *
 * <p>服务来自阿里云市场, 认证用 APPCODE; 复杂字段(商品图列表)以 JSON 字符串承载。
 *
 * <p>TODO 协议口径待联调确认: 文档 curl 示例为 {@code x-www-form-urlencoded} 且复杂字段为 JSON 字符串,
 * 若联调报参数错误, 需改为显式表单编码或 JSON body</p>
 *
 * @author Reach
 */
@ForestClient
@Component
@BaseRequest(
        baseURL = "${platform.ai.huiwa-base-url:https://genimage.market.alicloudapi.com}",
        headers = {
                "Authorization: APPCODE ${platform.ai.huiwa-app-code:}",
                "Content-Type: application/x-www-form-urlencoded"
        }
)
public interface HuiwaImageClient {

    /**
     * 提交商品场景图任务
     *
     * @param nonce           防重放随机串
     * @param itemImages      商品图列表 JSON 字符串
     * @param itemDescription 商品描述
     * @param count           出图张数
     * @param ratio           生成图比例
     * @param resolution      生成图分辨率
     * @return 提交响应
     */
    @Post("/aliyun/marketplace/api/scene-image")
    HuiwaImageRes.SubmitResponse submitSceneImage(
            @Header("X-Ca-Nonce") String nonce,
            @Body("itemImages") String itemImages,
            @Body("itemDescription") String itemDescription,
            @Body("count") Integer count,
            @Body("ratio") String ratio,
            @Body("resolution") String resolution);

    /**
     * 提交商品换背景任务
     *
     * <p>结果复用 {@link #queryImages} 查询; 接口路径以供应商文档为准(原文拼写为 replcae)</p>
     *
     * @param nonce      防重放随机串
     * @param itemImages 商品图列表 JSON 字符串(仅 1 张)
     * @param classifyId 商品类目编码
     * @param count      出图张数
     * @param scenes     背景参考图列表 JSON 字符串(仅 1 个, 参考图 ID/参考图 URL/文生背景提示词三选一)
     * @return 提交响应
     */
    @Post("/aliyun/marketplace/api/item-replcae-background")
    HuiwaImageRes.SubmitResponse submitItemReplaceBackground(
            @Header("X-Ca-Nonce") String nonce,
            @Body("itemImages") String itemImages,
            @Body("classifyId") Integer classifyId,
            @Body("count") Integer count,
            @Body("scenes") String scenes);

    /**
     * 提交商品套图任务
     *
     * @param nonce                    防重放随机串
     * @param itemImages               商品图列表 JSON 字符串(1-5 张)
     * @param scenes                   卖点图参考图列表 JSON 字符串
     * @param itemTitle                商品名称
     * @param itemDescription          商品描述
     * @param outputLanguage           卖点文案语言码
     * @param ratio                    生成图比例(对 A+ 图不生效)
     * @param resolution               生成图分辨率(对 A+ 图不生效)
     * @param sceneImgCount            场景图数量
     * @param sellPointImgCount        卖点图数量
     * @param detailImgNonWhiteBgCount 非白底细节图数量
     * @param detailImgWhiteBgCount    白底细节图数量
     * @param aplusNum                 普通 A+ 图数量
     * @param aplusProNum              高级 A+ 图(电脑端)数量
     * @param aplusProGenMobile        是否生成高级 A+ 图手机端(数量与电脑端一致)
     * @param aplusScenes              A+ 图参考图列表 JSON 字符串
     * @return 提交响应
     */
    @Post("/aliyun/marketplace/api/suite-imgs")
    HuiwaImageRes.SubmitResponse submitSuiteImages(
            @Header("X-Ca-Nonce") String nonce,
            @Body("itemImages") String itemImages,
            @Body("scenes") String scenes,
            @Body("itemTitle") String itemTitle,
            @Body("itemDescription") String itemDescription,
            @Body("outputLanguage") String outputLanguage,
            @Body("ratio") String ratio,
            @Body("resolution") String resolution,
            @Body("sceneImgCount") Integer sceneImgCount,
            @Body("sellPointImgCount") Integer sellPointImgCount,
            @Body("detailImgNonWhiteBgCount") Integer detailImgNonWhiteBgCount,
            @Body("detailImgWhiteBgCount") Integer detailImgWhiteBgCount,
            // TODO 联调确认参数名: 文档字段表写 aplusNum, 而 curl 示例写 aplusImgCount
            @Body("aplusNum") Integer aplusNum,
            @Body("aplusProNum") Integer aplusProNum,
            @Body("aplusProGenMobile") Boolean aplusProGenMobile,
            @Body("aplusScenes") String aplusScenes);

    /**
     * 查询图片生成结果
     *
     * @param nonce  防重放随机串
     * @param taskId 供应商任务号
     * @return 查询响应
     */
    @Get("/aliyun/marketplace/api/query-images")
    HuiwaImageRes.QueryResponse queryImages(
            @Header("X-Ca-Nonce") String nonce,
            @Query("taskId") Long taskId);
}
