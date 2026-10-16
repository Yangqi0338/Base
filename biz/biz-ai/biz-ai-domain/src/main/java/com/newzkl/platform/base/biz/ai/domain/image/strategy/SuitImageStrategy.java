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
 * <p>基于商品图与商品信息产出商品首图与商详套图;
 * 出图张数按类型分别指定并按张计费</p>
 */
@Component
public class SuitImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.DETAIL_PAGE_SET;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        if (StrUtil.isBlank(itemDescription)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品信息不能为空");
        }
        AiImageSuitSpec input = req.getSuit();
        // 两类出图类型至少选一类, 否则无可产出素材且计费张数为 0
        if (input == null || (!positive(input.getCoverCount()) && !positive(input.getDetailCount()))) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品首图与商详套图张数至少填一项");
        }
        AiImageSuitSpec spec = new AiImageSuitSpec(input.getCoverCount(), input.getDetailCount());
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.DETAIL_PAGE_SET, req.getImageUrls(),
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