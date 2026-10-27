package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

/**
 * 白底图策略（商品图文广告图）
 *
 * <p>单张商品图与广告文案生成单张图文海报, 恒出 1 张按 1 张计费;
 * 出图比例未传时由域内取场景配置默认, 供应商所需宽高由通道按比例换算, 无分辨率概念</p>
 */
@Component
public class WhiteBackgroundImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.WHITE_BG;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        AiImageBackgroundSpec background = req.getBackground();
        ThrowsException.isTrue(background == null, BaseErrorCode.PARAM.getCode(), "白底图参数缺失");
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.WHITE_BG,
                req.getImageUrls(), null, 1,
                req.getRatio(), null, null,
                new AiImageBackgroundSpec(background.getPrompt()));
    }
}
