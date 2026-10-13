package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

/**
 * 白底图策略（商品换背景）
 *
 * <p>单张白底商品图按商品类目匹配背景, 背景来自参考图 ID/参考图 URL/文生背景提示词三选一;
 * 输出尺寸跟随商品原图, 故不装配比例与分辨率; 系统默认 1 张, 供应商可覆盖张数</p>
 */
@Component
public class WhiteBackgroundImageStrategy implements AiImageSceneStrategy {

    private static final int DEFAULT_COUNT = 1;

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.WHITE_BG;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        AiImageBackgroundSpec background = req.getBackground();
        if (background == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品换背景参数缺失");
        }
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.WHITE_BG, req.getImageUrls(), null,
                req.getCount() != null ? req.getCount() : DEFAULT_COUNT, null, background, null, null);
    }
}