package com.newzkl.platform.base.biz.goods.domain.spu.tag.rule;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品标签规则测试
 *
 * <p>规则只读上下文做纯判断, 事实为空按不命中处理</p>
 *
 * @author KC
 */
@DisplayName("商品标签规则")
class GoodsTagRuleTest {

    private final DeliverWithin48hTagRule deliverRule = new DeliverWithin48hTagRule();
    private final ShortVideoTagRule shortVideoRule = new ShortVideoTagRule();

    @Test
    @DisplayName("48小时发货: 精确命中 48 小时内发货")
    void deliverRule_shouldMatchWithin48h() {
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H, deliverRule.tag());
        assertTrue(deliverRule.matches(context(SpuEnum.DeliverTimeType.DAY_LESS_2, null)));
        assertFalse(deliverRule.matches(context(SpuEnum.DeliverTimeType.DAY_LESS_1, null)));
        assertFalse(deliverRule.matches(context(SpuEnum.DeliverTimeType.DAY_LESS_3, null)));
        assertFalse(deliverRule.matches(context(null, null)));
    }

    @Test
    @DisplayName("短视频: 标记为 1 时命中")
    void shortVideoRule_shouldMatchUploaded() {
        assertEquals(GoodsTagEnum.SHORT_VIDEO, shortVideoRule.tag());
        assertTrue(shortVideoRule.matches(context(null, 1)));
        assertFalse(shortVideoRule.matches(context(null, 0)));
        assertFalse(shortVideoRule.matches(context(null, null)));
    }

    private static GoodsTagContext context(SpuEnum.DeliverTimeType deliverTimeType, Integer uploadVideoFlag) {
        return GoodsTagContext.builder()
                .deliverTimeType(deliverTimeType)
                .uploadVideoFlag(uploadVideoFlag)
                .build();
    }
}
