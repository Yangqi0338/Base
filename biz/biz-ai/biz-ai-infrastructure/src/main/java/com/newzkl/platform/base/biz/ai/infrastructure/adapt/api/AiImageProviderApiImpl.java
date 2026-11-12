package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageClient;
import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 生图供应商通道（电商策略图像生成）
 *
 * <p>提交前把平台图片逐张转存到供应商可访问的阿里云 OSS, 任一转存失败即整体中断;
 * 供应商以 genId 为任务号, 提交端点按场景区分、查询端点四场景共用, 状态以 genStatus 字符串表达,
 * 在本通道归一为域内状态;
 * 各场景出参字段互异(单图/套图列表/五屏分图), 在本通道归一为图片地址列表</p>
 *
 * @author Reach
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiImageProviderApiImpl implements AiImageProviderApi {

    /**
     * 失败原因最大长度
     * @ext 与任务失败原因列长度一致, 超长按首尾保留截断
     */
    private static final int FAIL_REASON_MAX_LENGTH = 500;

    /**
     * 电商策略图像生成客户端
     */
    private final ProductimgImageClient productimgImageClient;

    /**
     * AI 图片存储端口
     */
    private final AiImageStorageApi storageApi;

    /**
     * 提交生图任务
     *
     * <p>供应商仅认阿里云 OSS 地址, 先把绘制指令内的商品图逐张转存, 再按场景分发到对应提交端点;
     * 白底图与场景图由前端比例换算供应商所需宽高, 两个套图直接把比例作为画幅传入</p>
     *
     * @param command 绘制指令
     * @return 供应商任务号与调用追踪号
     */
    @Override
    public AiImageSubmitResult submit(AiImageDrawCommand command) {
        List<String> ossUrls = new ArrayList<>(command.getImageUrls().size());
        for (String imageUrl : command.getImageUrls()) {
            ossUrls.add(storageApi.transferToAliyunOss(imageUrl));
        }
        Long genId = switch (command.getScene()) {
            case WHITE_BG -> {
                int[] pixels = requireOutputPixels(command);
                yield productimgImageClient.submitImageTextAd(
                        command.getBackground().getPrompt(), ossUrls.get(0), pixels[0], pixels[1]);
            }
            case SCENE -> {
                int[] pixels = requireOutputPixels(command);
                yield productimgImageClient.submitMarketingAdSet(
                        command.getUserPrompt(), ossUrls.get(0), pixels[0], pixels[1],
                        command.getLen(), command.getPeople());
            }
            case MAIN_IMAGE_SET -> productimgImageClient.submitMainImageSet(
                    ossUrls, command.getRatio(), command.getUserInput());
            case DETAIL_PAGE_SET -> productimgImageClient.submitDetailPageSet(
                    ossUrls.get(0), command.getUserPrompt());
            case IMAGE_DESIGN -> throw new IllegalStateException("图片设计不支持异步供应商通道");
            case VIDEO_GENERATE -> throw new IllegalStateException("生图通道不支持视频场景");
        };
        return new AiImageSubmitResult(genId, null);
    }

    /**
     * 按比例取供应商所需输出像素
     *
     * <p>供应商图文广告图与营销广告套图只认宽高, 由平台统一传比例换算; 比例缺失即拒绝提交</p>
     *
     * @param command 绘制指令
     * @return 宽高数组 [宽, 高]
     */
    private static int[] requireOutputPixels(AiImageDrawCommand command) {
        int[] pixels = AiModelSceneCapability.ratioPixels(command.getScene(), command.getRatio());
        ThrowsException.isTrue(pixels == null, BaseErrorCode.PARAM.getCode(), "出图比例缺失或不在支持范围");
        return pixels;
    }

    /**
     * 查询生图任务结果
     *
     * <p>四场景共用同一查询端点, 场景仅用于出参字段归一</p>
     *
     * @param scene          场景卡片
     * @param providerTaskId 供应商任务号(genId)
     * @return 查询结果
     */
    @Override
    public AiImageDrawResult query(AiEnum.ModelSceneCode scene, Long providerTaskId) {
        ProductimgImageRes.QueryResponse response = productimgImageClient.query(providerTaskId);
        AiEnum.ImageDrawStatus status = mapStatus(response.getGenStatus());
        String errorMsg = status == AiEnum.ImageDrawStatus.FAILED ? failReason(response) : null;
        return new AiImageDrawResult(status, imageUrls(scene, response), null,
                JSONUtil.toJsonStr(response.getData()), errorMsg);
    }

    /**
     * 提取供应商失败原因
     *
     * <p>常规失败的原因在 data 的 message 与 type 内; 参数校验类失败(如工作流开始节点必填项缺失)不回 data,
     * 而是把错误 JSON 放在顶层 message 内, 取其 error 文案;
     * 都取不到时返回 null, 由上层以状态文案兜底</p>
     *
     * @param response 查询响应
     * @return 失败原因, 截断到任务失败原因列上限
     */
    private String failReason(ProductimgImageRes.QueryResponse response) {
        ProductimgImageRes.QueryData data = response.getData();
        String detail = data == null ? null : data.getMessage();
        if (StrUtil.isBlank(detail)) {
            detail = data == null ? null : data.getType();
        }
        if (StrUtil.isBlank(detail)) {
            String message = response.getMessage();
            if (JSONUtil.isTypeJSONObject(message)) {
                JSONObject messageJson = JSONUtil.parseObj(message, JSONConfig.create().setIgnoreError(true));
                detail = StrUtil.blankToDefault(messageJson.getStr("error"), messageJson.getStr("type"));
            } else {
                detail = message;
            }
        }
        return StrUtil.isBlank(detail) ? null : StrUtil.brief(detail, FAIL_REASON_MAX_LENGTH);
    }

    /**
     * 归一供应商任务状态
     *
     * @param genStatus 供应商状态字符串
     * @return 域内任务状态
     */
    private AiEnum.ImageDrawStatus mapStatus(String genStatus) {
        if ("success".equalsIgnoreCase(genStatus)) {
            return AiEnum.ImageDrawStatus.SUCCESS;
        }
        if ("failed".equalsIgnoreCase(genStatus)) {
            return AiEnum.ImageDrawStatus.FAILED;
        }
        return AiEnum.ImageDrawStatus.GENERATING;
    }

    /**
     * 按场景提取出图地址列表
     *
     * <p>详情页套图取 5 屏分图并在末位追加拼合长图: 长图不计费, 但供应商临时链接 24 小时后失效,
     * 必须与分图一并转存; 其余场景出图与计费张数一一对应</p>
     *
     * @param scene    场景卡片
     * @param response 查询响应
     * @return 出图地址列表, 执行中无出图返回空列表
     */
    private List<String> imageUrls(AiEnum.ModelSceneCode scene, ProductimgImageRes.QueryResponse response) {
        ProductimgImageRes.QueryData data = response.getData();
        if (data == null) {
            return List.of();
        }
        return switch (scene) {
            case WHITE_BG -> data.getImageUrl() == null ? List.of() : List.of(data.getImageUrl());
            case SCENE -> data.getImgs() == null ? List.of() : data.getImgs();
            case MAIN_IMAGE_SET -> data.getOutputImages() == null ? List.of() : data.getOutputImages();
            case DETAIL_PAGE_SET -> detailPageUrls(data);
            case IMAGE_DESIGN -> throw new IllegalStateException("图片设计不支持异步供应商通道");
            case VIDEO_GENERATE -> throw new IllegalStateException("生图通道不支持视频场景");
        };
    }

    /**
     * 详情页套图的产出地址
     *
     * @param data 查询响应对象
     * @return 5 屏分图在前、拼合长图在末位
     */
    private static List<String> detailPageUrls(ProductimgImageRes.QueryData data) {
        List<String> urls = new ArrayList<>(data.getImageList() == null ? List.of() : data.getImageList());
        if (data.getLongImage() != null && !data.getLongImage().isBlank()) {
            urls.add(data.getLongImage());
        }
        return urls;
    }
}
