package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 图片设计场景策略测试
 */
class ImageDesignSceneStrategyTest {

    @Test
    void buildsSingleOutputCommand() {
        AiImageDrawRequest req = new AiImageDrawRequest(1L, AiEnum.ModelSceneCode.IMAGE_DESIGN,
                List.of("https://img.example.com/ref.png"), "设计一张海报",
                5, "1:1", true, null, null, "key-1", 9L);

        AiImageDrawCommand command = new ImageDesignSceneStrategy().build(req);

        assertEquals(AiEnum.ModelSceneCode.IMAGE_DESIGN, command.getScene());
        assertEquals(1, command.getLen());
        assertEquals("设计一张海报", command.getUserPrompt());
        assertEquals(List.of("https://img.example.com/ref.png"), command.getImageUrls());
        assertEquals(9L, command.getSpuId());
    }
}
