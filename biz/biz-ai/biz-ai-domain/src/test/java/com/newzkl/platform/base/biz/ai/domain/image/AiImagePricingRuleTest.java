package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 生图算力计价规则测试
 *
 * <p>按张合计必须与扣费同源: 单张算力 × 出图张数; 倍乘溢出显式失败, 不静默环绕</p>
 *
 * @author KC
 */
@DisplayName("生图算力计价")
class AiImagePricingRuleTest {

    @Test
    @DisplayName("按张合计: 30 算力 × 5 张 = 150")
    void quote_shouldMultiplyByQuantity() {
        AiImagePrice unit = new AiImagePrice(30L, 20L);
        AiImageDrawCommand command = command(5);

        AiImagePrice quote = AiImagePricingRule.quote(unit, command);

        assertEquals(150L, quote.getRevenue());
        assertEquals(100L, quote.getModelCost());
    }

    @Test
    @DisplayName("张数为空或 0: 合计为 0, 由调用方按未配置拒绝")
    void quote_shouldBeZeroWhenQuantityMissing() {
        AiImagePrice quote = AiImagePricingRule.quote(new AiImagePrice(30L, 20L), command(null));

        assertEquals(0L, quote.getRevenue());
        assertEquals(0L, quote.getModelCost());
        assertEquals(false, quote.positive());
    }

    @Test
    @DisplayName("图片设计: 映射 IMAGE_DESIGN 档且固定 1 张")
    void priceCode_shouldMapImageDesign() {
        AiImageDrawCommand command = new AiImageDrawCommand(1L, AiEnum.ModelSceneCode.IMAGE_DESIGN,
                List.of(), "设计一张海报", 1, "1:1", null, null, null, null);

        assertEquals(AiEnum.MediaPriceCode.IMAGE_DESIGN, AiImagePricingRule.priceCode(command));
        assertEquals(1, AiImagePricingRule.quantity(command));
    }

    @Test
    @DisplayName("倍乘溢出: 显式抛算术异常")
    void times_shouldFailOnOverflow() {
        AiImagePrice unit = new AiImagePrice(Long.MAX_VALUE, 1L);

        assertThrows(ArithmeticException.class, () -> unit.times(2));
    }

    /**
     * 构造绘制指令
     *
     * @param len 出图张数
     * @return 绘制指令
     */
    private static AiImageDrawCommand command(Integer len) {
        return new AiImageDrawCommand(1L, AiEnum.ModelSceneCode.SCENE, List.of("https://img/1.png"),
                "prompt", len, "1:1", false, null, null, null);
    }
}
