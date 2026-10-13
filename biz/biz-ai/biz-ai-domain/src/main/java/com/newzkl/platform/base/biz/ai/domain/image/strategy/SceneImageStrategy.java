package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

/**
 * 场景图策略
 *
 * <p>商品主体自动提取 + 场景匹配融合, 商品图(1-4 张)生成置于真实/创意场景的高质量图;
 * 系统默认注入 1:1、4K、1 张, 模型场景配置与供应商可覆盖比例/分辨率/张数; 按张数计费</p>
 */
@Component
public class SceneImageStrategy implements AiImageSceneStrategy {

    private static final String DEFAULT_RATIO = "1:1";
    private static final String DEFAULT_RESOLUTION = "4K";
    private static final int DEFAULT_COUNT = 1;

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.SCENE;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req, String itemDescription) {
        if (StrUtil.isBlank(itemDescription)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品描述不能为空");
        }
        return new AiImageDrawCommand(
                req.getModelId(), AiEnum.ImageScene.SCENE,
                req.getImageUrls(),
                itemDescription,
                req.getCount() != null ? req.getCount() : DEFAULT_COUNT,
                null,
                null,
                StrUtil.blankToDefault(req.getRatio(), DEFAULT_RATIO),
                StrUtil.blankToDefault(req.getResolution(), DEFAULT_RESOLUTION));
    }
}
