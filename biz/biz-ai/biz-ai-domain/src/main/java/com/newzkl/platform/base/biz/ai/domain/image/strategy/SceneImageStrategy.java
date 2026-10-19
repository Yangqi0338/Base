package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import org.springframework.stereotype.Component;

/**
 * 场景图策略（营销广告套图）
 *
 * <p>单张商品图结合用户意图产出 1~5 张营销广告套图, 按张计费;
 * 用户意图可空, 人群开关未传时由域内取场景配置默认</p>
 */
@Component
public class SceneImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ImageScene scene() {
        return AiEnum.ImageScene.SCENE;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ImageScene.SCENE,
                req.getImageUrls(), StrUtil.emptyToNull(req.getUserPrompt()),
                req.getLen(), req.getWidth(), req.getHeight(),
                null, req.getPeople(), null, null);
    }
}
