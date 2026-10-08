package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.infrastructure.huiwa.HuiwaImageClient;
import com.newzkl.platform.base.biz.ai.infrastructure.huiwa.HuiwaImageRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawStatus;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * 生图绘制端口实现（对接绘蛙/阿里云市场）
 *
 * <p>场景卡片 → 绘蛙接口的映射只在此收敛: 场景图走 scene-image, 商品套图走 suite-imgs, 结果统一走 query-images</p>
 *
 * <p>TODO 联调确认可选参数的省略语义: 参考图列表为空时传 null, 需确认绘蛙侧按"未传"而非"空列表"处理</p>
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

    private final HuiwaImageClient huiwaImageClient;

    @Override
    public Long submit(AiImageDrawCommand command) {
        HuiwaImageRes.SubmitResponse res = switch (command.getScene()) {
            case SCENE -> huiwaImageClient.submitSceneImage(nonce(), toItemImagesJson(command.getImageUrls()),
                    command.getItemDescription(), command.getCount(), command.getRatio(), command.getResolution());
            case WHITE_BG -> submitItemReplaceBackground(command);
            case SUIT -> submitSuit(command, toItemImagesJson(command.getImageUrls()));
            default -> throw new BusinessException(BaseErrorCode.PARAM, command.getScene().getValue() + "场景暂未开放");
        };
        if (res == null || !Boolean.TRUE.equals(res.getSuccess()) || res.getTaskId() == null) {
            throw new BusinessException(BaseErrorCode.REMOTE,
                    "生图任务提交失败: " + (res != null ? res.getErrorMsg() : null));
        }
        log.info("绘蛙生图提交成功 scene={} providerTaskId={}", command.getScene(), res.getTaskId());
        return res.getTaskId();
    }

    @Override
    public AiImageDrawResult query(Long providerTaskId) {
        HuiwaImageRes.QueryResponse res = huiwaImageClient.queryImages(nonce(), providerTaskId);
        if (res == null) {
            return new AiImageDrawResult(AiImageDrawStatus.GENERATING, null, null, null, "生图结果查询无响应");
        }
        String detail = JSONUtil.toJsonStr(res);
        if (!Boolean.TRUE.equals(res.getSuccess())) {
            return new AiImageDrawResult(AiImageDrawStatus.FAILED, null, res.getStatusValue(),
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
            throw new BusinessException(BaseErrorCode.PARAM, "商品换背景参数缺失");
        }
        Integer classifyId = background.getClassifyId() != null ? background.getClassifyId().getCode() : null;
        return huiwaImageClient.submitItemReplaceBackground(nonce(), toItemImagesJson(command.getImageUrls()),
                classifyId, command.getCount(), toBackgroundScenesJson(background));
    }

    /**
     * 提交商品套图任务
     *
     * @param command    绘制指令
     * @param itemImages 商品图列表 JSON 字符串
     * @return 提交响应
     */
    private HuiwaImageRes.SubmitResponse submitSuit(AiImageDrawCommand command, String itemImages) {
        AiImageSuitSpec suit = command.getSuit();
        if (suit == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品套图参数缺失");
        }
        return huiwaImageClient.submitSuiteImages(nonce(), itemImages, toScenesJson(suit.sceneRefImageUrls()),
                command.getItemTitle(), command.getItemDescription(), suit.outputLanguage(),
                command.getRatio(), command.getResolution(), suit.sceneImgCount(), suit.sellPointImgCount(),
                suit.detailImgNonWhiteBgCount(), suit.detailImgWhiteBgCount(),
                suit.aplusNum(), suit.aplusProNum(), suit.aplusProGenMobile(),
                toScenesJson(suit.aplusRefImageUrls()));
    }

    /**
     * 供应商状态值 → 领域状态
     *
     * @param statusValue 供应商状态值
     * @return 领域状态, 为空视为生成中
     */
    private static AiImageDrawStatus mapStatus(Integer statusValue) {
        if (statusValue == null) {
            return AiImageDrawStatus.GENERATING;
        }
        if (statusValue == STATUS_SUCCESS) {
            return AiImageDrawStatus.SUCCESS;
        }
        if (statusValue == STATUS_GENERATING) {
            return AiImageDrawStatus.GENERATING;
        }
        if (statusValue == STATUS_REVIEW_REJECTED) {
            return AiImageDrawStatus.REVIEW_REJECTED;
        }
        return AiImageDrawStatus.FAILED;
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
     * 组装绘蛙参考图列表 JSON
     *
     * @param imageUrls 参考图地址列表
     * @return JSON 数组字符串, 空列表返回 null 以便省略该参数
     */
    private static String toScenesJson(List<String> imageUrls) {
        if (CollUtil.isEmpty(imageUrls)) {
            return null;
        }
        JSONArray array = new JSONArray();
        for (String imageUrl : imageUrls) {
            array.add(new JSONObject().set("imageUrl", imageUrl));
        }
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
