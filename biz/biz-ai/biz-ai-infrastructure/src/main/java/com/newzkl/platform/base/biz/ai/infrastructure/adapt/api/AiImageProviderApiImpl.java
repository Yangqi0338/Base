package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageClient;
import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 生图供应商通道（电商策略图像生成）
 *
 * <p>提交前把平台图片逐张转存到供应商可访问的阿里云 OSS, 任一转存失败即整体中断;
 * 供应商以 genId 为任务号, 查询端点按场景区分, 状态以 genStatus 字符串表达, 在本通道归一为域内状态;
 * 各场景出参字段互异(单图/套图列表/五屏分图), 在本通道归一为图片地址列表, 拼合长图只进 detailJson</p>
 *
 * @author Reach
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiImageProviderApiImpl implements AiImageProviderApi {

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
     * <p>供应商仅认阿里云 OSS 地址, 先把绘制指令内的商品图逐张转存,
     * 再按场景分发到对应提交端点</p>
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
            case WHITE_BG -> productimgImageClient.submitImageTextAd(
                    command.getBackground().getPrompt(), ossUrls.get(0),
                    command.getWidth(), command.getHeight());
            case SCENE -> productimgImageClient.submitMarketingAdSet(
                    command.getUserPrompt(), ossUrls.get(0),
                    command.getWidth(), command.getHeight(), command.getLen(), command.getPeople());
            case MAIN_IMAGE_SET -> productimgImageClient.submitMainImageSet(
                    ossUrls, command.getFormatMode(), command.getUserInput());
            case DETAIL_PAGE_SET -> productimgImageClient.submitDetailPageSet(
                    ossUrls.get(0), command.getUserPrompt());
        };
        return new AiImageSubmitResult(genId, null);
    }

    /**
     * 查询生图任务结果
     *
     * @param scene          场景卡片
     * @param providerTaskId 供应商任务号(genId)
     * @return 查询结果
     */
    @Override
    public AiImageDrawResult query(AiEnum.ImageScene scene, Long providerTaskId) {
        ProductimgImageRes.QueryResponse response =
                productimgImageClient.query(scenePath(scene), providerTaskId);
        AiEnum.ImageDrawStatus status = mapStatus(response.getGenStatus());
        String errorMsg = status == AiEnum.ImageDrawStatus.FAILED ? response.getMessage() : null;
        return new AiImageDrawResult(status, imageUrls(scene, response), null,
                JSONUtil.toJsonStr(response.getData()), errorMsg);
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
     * <p>详情页套图的拼合长图不计入产出(不计费、不展示), 只进 detailJson</p>
     *
     * @param scene    场景卡片
     * @param response 查询响应
     * @return 出图地址列表, 执行中无出图返回空列表
     */
    private List<String> imageUrls(AiEnum.ImageScene scene, ProductimgImageRes.QueryResponse response) {
        ProductimgImageRes.QueryData data = response.getData();
        if (data == null) {
            return List.of();
        }
        return switch (scene) {
            case WHITE_BG -> data.getImageUrl() == null ? List.of() : List.of(data.getImageUrl());
            case SCENE -> data.getImgs() == null ? List.of() : data.getImgs();
            case MAIN_IMAGE_SET -> data.getOutputImages() == null ? List.of() : data.getOutputImages();
            case DETAIL_PAGE_SET -> data.getImageList() == null ? List.of() : data.getImageList();
        };
    }

    /**
     * 场景卡片到供应商场景路径
     *
     * @param scene 场景卡片
     * @return 供应商场景路径
     */
    private String scenePath(AiEnum.ImageScene scene) {
        return switch (scene) {
            case WHITE_BG -> ProductimgImageClient.PATH_IMAGE_TEXT_AD;
            case SCENE -> ProductimgImageClient.PATH_MARKETING_AD_SET;
            case MAIN_IMAGE_SET -> ProductimgImageClient.PATH_MAIN_IMAGE_SET;
            case DETAIL_PAGE_SET -> ProductimgImageClient.PATH_DETAIL_PAGE_SET;
        };
    }
}
