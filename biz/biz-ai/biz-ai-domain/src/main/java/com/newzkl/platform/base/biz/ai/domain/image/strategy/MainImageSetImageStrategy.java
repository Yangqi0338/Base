package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import org.springframework.stereotype.Component;

/**
 * 商品主图套图策略
 *
 * <p>1~5 张同 SKU 商品图一次产出 5 张风格统一、内容互补的非白底主图, 固定按 5 张计费;
 * 画幅支持 1:1/3:4, 未传时由域内取场景配置默认</p>
 */
@Component
public class MainImageSetImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.MAIN_IMAGE_SET;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.MAIN_IMAGE_SET,
                req.getImageUrls(), null, 5,
                null, null, req.getFormatMode(), null,
                StrUtil.emptyToNull(req.getUserInput()), null);
    }
}
