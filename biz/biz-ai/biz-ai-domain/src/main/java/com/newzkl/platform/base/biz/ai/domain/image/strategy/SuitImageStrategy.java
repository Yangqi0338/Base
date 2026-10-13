package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

/**
 * 商品详情页（商详套图）策略
 *
 * <p>基于商品图与商品信息产出商品首图与商详套图, 商品类目决定场景匹配, 质量档位决定生成效果;
 * 质量档缺省优先取场景扩展配置, 均未指定时回退「效果更优」; 出图张数按类型分别指定并按张计费</p>
 */
@Component
public class SuitImageStrategy implements AiImageSceneStrategy {

    /**
     * 生图质量兜底档位
     * @ext 场景扩展配置未指定质量档时回退
     */
    private static final AiEnum.ImageTaskQuality DEFAULT_TASK_QUALITY = AiEnum.ImageTaskQuality.PRO;

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.SUIT;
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
        // 两类出图类型至少选一类, 否则无可产出素材且计费张数为 0
        if (!positive(input.getCoverCount()) && !positive(input.getDetailCount())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品首图与商详套图张数至少填一项");
        }
        AiEnum.ImageTaskQuality taskQuality = input.getTaskQuality() != null
                ? input.getTaskQuality() : DEFAULT_TASK_QUALITY;
        AiImageSuitSpec spec = new AiImageSuitSpec(input.getImageContentType(), taskQuality,
                input.getCoverCount(), input.getDetailCount());
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.SUIT, req.getImageUrls(),
                itemDescription, null, spec, null, req.getRatio(), null);
    }

    /**
     * 张数是否为正
     *
     * @param count 张数
     * @return 非空且大于 0 返回 true
     */
    private static boolean positive(Integer count) {
        return count != null && count > 0;
    }
}