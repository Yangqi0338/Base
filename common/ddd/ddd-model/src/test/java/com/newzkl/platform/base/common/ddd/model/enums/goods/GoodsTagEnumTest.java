package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品标签解析测试
 *
 * <p>本期只判断「48小时发货」, 其余标签只建枚举不输出</p>
 *
 * @author KC
 */
@DisplayName("商品标签解析")
class GoodsTagEnumTest {

    @Test
    @DisplayName("48小时发货: 发货时效命中时输出唯一标签")
    void resolve_shouldHitDeliverWithin48h() {
        List<GoodsTagVO> tags = GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_2, null);

        assertEquals(1, tags.size());
        GoodsTagVO tag = tags.get(0);
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), tag.getCode());
        assertEquals("48小时发货", tag.getName());
        assertEquals(GoodsTagEnum.Type.SERVICE.getCode(), tag.getType());
    }

    @Test
    @DisplayName("48小时发货: 其它发货时效不命中")
    void resolve_shouldMissOtherDeliverTimeTypes() {
        assertTrue(GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_1, null).isEmpty());
        assertTrue(GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_3, null).isEmpty());
        assertTrue(GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_7, null).isEmpty());
        assertTrue(GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_MORE_7, null).isEmpty());
    }

    @Test
    @DisplayName("48小时发货: 发货时效为空不命中")
    void resolve_shouldMissNullDeliverTimeType() {
        assertTrue(GoodsTagEnum.resolve(null, null).isEmpty());
    }

    @Test
    @DisplayName("短视频: 有视频标记时输出")
    void resolve_shouldHitShortVideo() {
        List<GoodsTagVO> tags = GoodsTagEnum.resolve(null, 1);

        assertEquals(1, tags.size());
        GoodsTagVO tag = tags.get(0);
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), tag.getCode());
        assertEquals("短视频", tag.getName());
        assertEquals(GoodsTagEnum.Type.CONTENT.getCode(), tag.getType());
    }

    @Test
    @DisplayName("短视频: 无视频标记或标记为空不输出")
    void resolve_shouldMissWithoutVideo() {
        assertTrue(GoodsTagEnum.resolve(null, 0).isEmpty());
        assertTrue(GoodsTagEnum.resolve(null, null).isEmpty());
    }

    @Test
    @DisplayName("短视频与48小时发货同时命中时按优先级排序")
    void resolve_shouldOrderShortVideoBeforeDeliver() {
        List<GoodsTagVO> tags = GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_2, 1);

        assertEquals(2, tags.size());
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), tags.get(0).getCode());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), tags.get(1).getCode());
    }

    @Test
    @DisplayName("枚举定义图片中的 7 个标签并按优先级排序")
    void enum_shouldDefineAllTagsInPriorityOrder() {
        List<String> orderedNames = java.util.Arrays.stream(GoodsTagEnum.values())
                .sorted(java.util.Comparator.comparing(GoodsTagEnum::getPriority))
                .map(GoodsTagEnum::getValue)
                .toList();

        assertEquals(List.of("知链·已存证", "短视频", "低售后率", "七天无理由",
                "48小时发货", "包邮", "供货稳定"), orderedNames);
    }

    @Test
    @DisplayName("未接入判断的标签不输出")
    void resolve_shouldOnlyOutputImplementedTags() {
        for (SpuEnum.DeliverTimeType deliverTimeType : SpuEnum.DeliverTimeType.values()) {
            List<GoodsTagVO> tags = GoodsTagEnum.resolve(deliverTimeType, null);
            assertTrue(tags.stream().allMatch(tag ->
                    GoodsTagEnum.DELIVER_WITHIN_48H.getCode().equals(tag.getCode())));
        }
    }
}
