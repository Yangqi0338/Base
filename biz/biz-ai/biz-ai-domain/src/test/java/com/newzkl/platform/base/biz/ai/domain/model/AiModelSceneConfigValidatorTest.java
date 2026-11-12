package com.newzkl.platform.base.biz.ai.domain.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneSaveReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 模型场景配置校验测试（图片设计分支）
 */
class AiModelSceneConfigValidatorTest {

    @Test
    void validImageDesignConfigPasses() {
        assertDoesNotThrow(() ->
                AiModelSceneConfigValidator.validate(AiEnum.ModelSceneCode.IMAGE_DESIGN, designScene()));
    }

    @Test
    void imageDesignRejectsNonSingleOutputCount() {
        AiModelSceneSaveReq scene = designScene();
        scene.setOutputCountLimit(2);

        assertThrows(BusinessException.class, () ->
                AiModelSceneConfigValidator.validate(AiEnum.ModelSceneCode.IMAGE_DESIGN, scene));
    }

    @Test
    void imageDesignRequiresRatio() {
        AiModelSceneSaveReq scene = designScene();
        scene.setRatios(null);

        assertThrows(BusinessException.class, () ->
                AiModelSceneConfigValidator.validate(AiEnum.ModelSceneCode.IMAGE_DESIGN, scene));
    }

    @Test
    void imageDesignRejectsUnsupportedRatio() {
        AiModelSceneSaveReq scene = designScene();
        scene.setRatios(List.of("3:4"));

        assertThrows(BusinessException.class, () ->
                AiModelSceneConfigValidator.validate(AiEnum.ModelSceneCode.IMAGE_DESIGN, scene));
    }

    private static AiModelSceneSaveReq designScene() {
        AiModelSceneSaveReq scene = new AiModelSceneSaveReq();
        scene.setSceneCode(AiEnum.ModelSceneCode.IMAGE_DESIGN.name());
        scene.setSceneName("图片设计");
        scene.setEnabled(true);
        scene.setInputImageCount(1);
        scene.setInputImageSizeMaxKb(20480);
        scene.setInputImageWidthMin(240);
        scene.setInputImageWidthMax(8000);
        scene.setInputImageHeightMin(240);
        scene.setInputImageHeightMax(8000);
        scene.setInputImageRatioMax(8);
        scene.setDescriptionLimit(1000);
        scene.setRatios(List.of("1:1"));
        scene.setOutputCountLimit(1);
        scene.setOutputWidthMin(768);
        scene.setOutputWidthMax(2048);
        scene.setOutputHeightMin(768);
        scene.setOutputHeightMax(2048);
        scene.setOutputRatioMax(8);
        return scene;
    }
}
