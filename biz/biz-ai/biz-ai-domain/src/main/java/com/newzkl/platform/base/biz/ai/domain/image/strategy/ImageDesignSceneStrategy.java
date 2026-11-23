package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import org.springframework.stereotype.Component;

/**
 * 图片设计场景策略
 *
 * <p>文字描述 + 可选参考图生成单张图片; 出图比例空时由域内取场景配置默认</p>
 */
@Component
public class ImageDesignSceneStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ModelSceneCode scene() {
        return AiEnum.ModelSceneCode.IMAGE_DESIGN;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ModelSceneCode.IMAGE_DESIGN,
                req.getImageUrls(), StrUtil.emptyToNull(req.getUserPrompt()),
                1, req.getRatio(), null, null, null, req.getSpuId());
    }
}
