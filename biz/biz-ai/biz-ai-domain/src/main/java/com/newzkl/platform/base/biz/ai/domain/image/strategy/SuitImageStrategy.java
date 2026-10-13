package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskQuality;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

/**
 * 商品详情页（商详套图）策略
 *
 * <p>基于商品图与商品信息批量产出商详套图, 商品类目决定场景匹配, 质量档位决定生成效果;
 * 质量档缺省优先取场景扩展配置, 均未指定时回退「效果更优」; 出图张数由请求决定并按张计费</p>
 */
@Component
public class SuitImageStrategy implements AiImageSceneStrategy {

    /**
     * 生图质量兜底档位
     * @ext 场景扩展配置未指定质量档时回退
     */
    private static final AiImageTaskQuality DEFAULT_TASK_QUALITY = AiImageTaskQuality.PRO;

    @Override
    public AiImageScene scene() {
        return AiImageScene.SUIT;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        if (StrUtil.isBlank(itemDescription)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品信息不能为空");
        }
        AiImageSuitSpec input = req.getSuit();
        if (input == null || input.getImageContentType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品类目不能为空");
        }
        AiImageTaskQuality taskQuality = input.getTaskQuality() != null
                ? input.getTaskQuality() : DEFAULT_TASK_QUALITY;
        AiImageSuitSpec spec = new AiImageSuitSpec(input.getImageContentType(), taskQuality);
        return new AiImageDrawCommand(req.getModelId(), AiImageScene.SUIT, req.getImageUrls(),
                itemDescription, req.getCount(), spec, null, req.getRatio(), null);
    }
}