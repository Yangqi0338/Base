package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * 白底图策略
 *
 * <p>白底图与场景图使用相同请求参数和绘蛙接口，仅使用独立场景编码。</p>
 */
@Component
public class WhiteBackgroundImageStrategy implements AiImageSceneStrategy {

    private static final String DEFAULT_RATIO = "1:1";
    private static final String DEFAULT_RESOLUTION = "2K";
    private static final int DEFAULT_COUNT = 1;

    @Override
    public AiImageScene scene() {
        return AiImageScene.WHITE_BG;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        if (StrUtil.isBlank(itemDescription)) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品描述不能为空");
        }
        return new AiImageDrawCommand(req.modelId(), AiImageScene.WHITE_BG, req.imageUrls(), null,
                itemDescription, req.count() != null ? req.count() : DEFAULT_COUNT, null,
                StrUtil.blankToDefault(req.ratio(), DEFAULT_RATIO),
                StrUtil.blankToDefault(req.resolution(), DEFAULT_RESOLUTION));
    }
}
