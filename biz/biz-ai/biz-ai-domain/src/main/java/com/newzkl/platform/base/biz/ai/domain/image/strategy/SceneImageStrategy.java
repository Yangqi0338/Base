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
 * 用户意图可空, 出图比例与人群开关未传时由域内取场景配置默认</p>
 */
@Component
public class SceneImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ModelSceneCode scene() {
        return AiEnum.ModelSceneCode.SCENE;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ModelSceneCode.SCENE,
                req.getImageUrls(), StrUtil.emptyToNull(req.getUserPrompt()),
                req.getLen(), req.getRatio(), req.getPeople(), null, null, req.getSpuId());
    }
}
