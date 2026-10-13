package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.infrastructure.huiwa.HuiwaImageClient;
import com.newzkl.platform.base.biz.ai.infrastructure.huiwa.HuiwaImageRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * 生图绘制端口实现（对接绘蛙/阿里云市场）
 *
 * <p>场景卡片 → 绘蛙接口的映射只在此收敛: 场景图走 scene-image, 白底图走 item-replcae-background,
 * 商详套图走 item-detail-pics, 结果统一走 query-images</p>
 *
 * @author Reach
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiImageProviderApiImpl implements AiImageProviderApi {

    /**
     * 供应商状态值: 生成中
     */
    private static final int STATUS_GENERATING = 2;

    /**
     * 供应商状态值: 生成成功
     */
    private static final int STATUS_SUCCESS = 4;

    /**
     * 供应商状态值: 安全审核不通过
     */
    private static final int STATUS_REVIEW_REJECTED = -2;

    /**
     * 出图类型: 商品首图
     */
    private static final int IMAGE_TYPE_COVER = 1;

    /**
     * 出图类型: 商详套图
     */
    private static final int IMAGE_TYPE_DETAIL_SUIT = 5;

    private final HuiwaImageClient huiwaImageClient;

    @Override
    public AiImageSubmitResult submit(AiImageDrawCommand command) {
        HuiwaImageRes.SubmitResponse res = switch (command.getScene()) {
            case SCENE -> huiwaImageClient.submitSceneImage(nonce(), toItemImagesJson(command.getImageUrls()),
                    command.getItemDescription(), command.getCount(), command.getRatio(), command.getResolution());
            case WHITE_BG -> submitItemReplaceBackground(command);
            case SUIT -> submitSuit(command);
            default -> throw new PlatformException(BaseErrorCode.PARAM.getCode(), command.getScene().getValue() + "场景暂未开放");
        };
        if (res == null || !Boolean.TRUE.equals(res.getSuccess()) || res.getTaskId() == null) {
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(),
                    "生图任务提交失败: " + (res != null ? res.getErrorMsg() : null));
        }
        log.info("绘蛙生图提交成功 scene={} providerTaskId={} traceId={}",
                command.getScene(), res.getTaskId(), res.getTraceId());
        return new AiImageSubmitResult(res.getTaskId(), res.getTraceId());
    }

    @Override
    public AiImageDrawResult query(Long providerTaskId) {
        HuiwaImageRes.QueryResponse res = huiwaImageClient.queryImages(nonce(), providerTaskId);
        if (res == null) {
            return new AiImageDrawResult(AiEnum.ImageDrawStatus.GENERATING, null, null, null, "生图结果查询无响应");
        }
        String detail = JSONUtil.toJsonStr(res);
        if (!Boolean.TRUE.equals(res.getSuccess())) {
            return new AiImageDrawResult(AiEnum.ImageDrawStatus.FAILED, null, res.getStatusValue(),
                    detail, res.getErrorMsg());
        }
        return new AiImageDrawResult(mapStatus(res.getStatusValue()), res.getImageUrls(),
                res.getStatusValue(), detail, res.getErrorMsg());
    }

    /**
     * 提交商品换背景任务
     *
     * @param command 绘制指令
     * @return 提交响应
     */
    private HuiwaImageRes.SubmitResponse submitItemReplaceBackground(AiImageDrawCommand command) {
        AiImageBackgroundSpec background = command.getBackground();
        if (background == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品换背景参数缺失");
        }
        Integer classifyId = background.getClassifyId() != null ? background.getClassifyId().getCode() : null;
        return huiwaImageClient.submitItemReplaceBackground(nonce(), toItemImagesJson(command.getImageUrls()),
                classifyId, command.getCount(), toBackgroundScenesJson(background));
    }

    /**
     * 提交生成商品详情页任务（商详套图）
     *
     * <p>只接入必填参数、出图类型配置与可选比例: 商品类目随商品图下发, 出图张数按类型分别下发</p>
     *
     * @param command 绘制指令
     * @return 提交响应
     */
    private HuiwaImageRes.SubmitResponse submitSuit(AiImageDrawCommand command) {
        AiImageSuitSpec suit = command.getSuit();
        if (suit == null || suit.getImageContentType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品类目缺失");
        }
        Integer taskQuality = suit.getTaskQuality() != null ? suit.getTaskQuality().getCode() : null;
        return huiwaImageClient.submitItemDetailPics(nonce(),
                toDetailItemImagesJson(command.getImageUrls(), suit.getImageContentType()),
                command.getItemDescription(), taskQuality,
                toDetailPageImageTypeConfigsJson(suit), command.getRatio());
    }

    /**
     * 供应商状态值 → 领域状态
     *
     * @param statusValue 供应商状态值
     * @return 领域状态, 为空视为生成中
     */
    private static AiEnum.ImageDrawStatus mapStatus(Integer statusValue) {
        if (statusValue == null) {
            return AiEnum.ImageDrawStatus.GENERATING;
        }
        if (statusValue == STATUS_SUCCESS) {
            return AiEnum.ImageDrawStatus.SUCCESS;
        }
        if (statusValue == STATUS_GENERATING) {
            return AiEnum.ImageDrawStatus.GENERATING;
        }
        if (statusValue == STATUS_REVIEW_REJECTED) {
            return AiEnum.ImageDrawStatus.REVIEW_REJECTED;
        }
        return AiEnum.ImageDrawStatus.FAILED;
    }

    /**
     * 组装绘蛙商品图列表 JSON
     *
     * @param imageUrls 商品图地址列表
     * @return JSON 数组字符串
     */
    private static String toItemImagesJson(List<String> imageUrls) {
        JSONArray array = new JSONArray();
        for (String imageUrl : imageUrls) {
            array.add(new JSONObject().set("originalImageUrl", imageUrl));
        }
        return array.toString();
    }

    /**
     * 组装绘蛙商详套图商品图列表 JSON
     *
     * <p>每项带商品类目编码, 供供应商按类目匹配生成策略</p>
     *
     * @param imageUrls        商品图地址列表
     * @param imageContentType 商品类目
     * @return JSON 数组字符串
     */
    private static String toDetailItemImagesJson(List<String> imageUrls, AiEnum.ImageClassify imageContentType) {
        JSONArray array = new JSONArray();
        for (String imageUrl : imageUrls) {
            array.add(new JSONObject()
                    .set("originalImageUrl", imageUrl)
                    .set("imageContentType", imageContentType.getCode()));
        }
        return array.toString();
    }

    /**
     * 组装绘蛙出图类型配置列表 JSON
     *
     * <p>按请求的出图类型张数组装, 计数为空或非正的类型不下发</p>
     *
     * @param suit 商详套图专属参数(含商品首图与商详套图张数)
     * @return JSON 数组字符串
     */
    private static String toDetailPageImageTypeConfigsJson(AiImageSuitSpec suit) {
        JSONArray array = new JSONArray();
        addDetailPageImageType(array, IMAGE_TYPE_COVER, suit.getCoverCount());
        addDetailPageImageType(array, IMAGE_TYPE_DETAIL_SUIT, suit.getDetailCount());
        return array.toString();
    }

    /**
     * 追加一个出图类型配置项
     *
     * @param array 出图类型配置列表
     * @param type  出图类型码
     * @param count 出图张数, 空或非正跳过
     */
    private static void addDetailPageImageType(JSONArray array, int type, Integer count) {
        if (count == null || count <= 0) {
            return;
        }
        array.add(new JSONObject()
                .set("imageType", type)
                .set("outputSize", count));
    }

    /**
     * 组装绘蛙商品换背景参考图列表 JSON
     *
     * <p>只允许 1 个元素, 背景来源为文生背景提示词</p>
     *
     * @param background 换背景专属参数
     * @return JSON 数组字符串
     */
    private static String toBackgroundScenesJson(AiImageBackgroundSpec background) {
        JSONArray array = new JSONArray();
        array.add(new JSONObject().set("prompt", background.getPrompt()));
        return array.toString();
    }

    /**
     * 生成防重放随机串
     *
     * @return 随机串
     */
    private static String nonce() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}