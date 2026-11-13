package com.newzkl.platform.base.biz.goods.domain.spu.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.tag.rule.DeliverWithin48hTagRule;
import com.newzkl.platform.base.biz.goods.domain.spu.tag.rule.ShortVideoTagRule;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品标签解析器测试
 *
 * <p>规则注册顺序不影响输出, 排序只认枚举优先级; 未注册规则的标签不输出</p>
 *
 * @author KC
 */
@DisplayName("商品标签解析器")
class GoodsTagResolverTest {

    @Test
    @DisplayName("按枚举优先级排序, 与规则注册顺序无关")
    void resolve_shouldOrderByTagPriority() {
        GoodsTagResolver resolver = new GoodsTagResolver(
                List.of(new DeliverWithin48hTagRule(), new ShortVideoTagRule()));

        List<GoodsTagVO> tags = resolver.resolve(context(SpuEnum.DeliverTimeType.DAY_LESS_2, 1));

        assertEquals(2, tags.size());
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), tags.get(0).getCode());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), tags.get(1).getCode());
    }

    @Test
    @DisplayName("未注册规则的标签不输出")
    void resolve_shouldOnlyOutputRegisteredRules() {
        GoodsTagResolver resolver = new GoodsTagResolver(List.of(new DeliverWithin48hTagRule()));

        List<GoodsTagVO> tags = resolver.resolve(context(SpuEnum.DeliverTimeType.DAY_LESS_2, 1));

        assertEquals(1, tags.size());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), tags.get(0).getCode());
    }

    @Test
    @DisplayName("无规则或无命中返回空列表")
    void resolve_shouldReturnEmptyWhenNoRuleOrNoMatch() {
        assertTrue(new GoodsTagResolver(List.of()).resolve(context(null, null)).isEmpty());
        assertTrue(new GoodsTagResolver(List.of(new DeliverWithin48hTagRule(), new ShortVideoTagRule()))
                .resolve(context(SpuEnum.DeliverTimeType.DAY_LESS_3, null)).isEmpty());
    }

    private static GoodsTagContext context(SpuEnum.DeliverTimeType deliverTimeType, Integer uploadVideoFlag) {
        return GoodsTagContext.builder()
                .deliverTimeType(deliverTimeType)
                .uploadVideoFlag(uploadVideoFlag)
                .build();
    }
}
