package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 生图场景策略工厂
 *
 * <p>按场景卡片路由到对应策略; 未开放场景(如白底主图)在此统一拦截</p>
 */
@Component
public class AiImageSceneStrategyFactory {

    private final Map<AiImageScene, AiImageSceneStrategy> strategyMap = new EnumMap<>(AiImageScene.class);

    public AiImageSceneStrategyFactory(List<AiImageSceneStrategy> strategies) {
        for (AiImageSceneStrategy strategy : strategies) {
            strategyMap.put(strategy.scene(), strategy);
        }
    }

    /**
     * 取场景策略
     *
     * @param scene 场景卡片
     * @return 场景策略
     * @throws BusinessException 场景未开放时抛出
     */
    public AiImageSceneStrategy get(AiImageScene scene) {
        AiImageSceneStrategy strategy = strategyMap.get(scene);
        if (strategy == null) {
            throw new BusinessException(BaseErrorCode.PARAM, scene.getValue() + "场景暂未开放");
        }
        return strategy;
    }
}
