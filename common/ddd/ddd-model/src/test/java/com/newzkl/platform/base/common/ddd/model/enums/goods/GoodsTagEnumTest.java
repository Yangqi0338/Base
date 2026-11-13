package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 商品标签枚举契约测试
 *
 * <p>枚举只承载定义与优先级; 命中判断由规则实现覆盖</p>
 *
 * @author KC
 */
@DisplayName("商品标签枚举")
class GoodsTagEnumTest {

    @Test
    @DisplayName("定义图片中的 7 个标签并按优先级排序")
    void enum_shouldDefineAllTagsInPriorityOrder() {
        List<String> orderedNames = Arrays.stream(GoodsTagEnum.values())
                .sorted(Comparator.comparing(GoodsTagEnum::getPriority))
                .map(GoodsTagEnum::getValue)
                .toList();

        assertEquals(List.of("知链·已存证", "短视频", "低售后率", "七天无理由",
                "48小时发货", "包邮", "供货稳定"), orderedNames);
    }

    @Test
    @DisplayName("出参映射编码、文案与分组")
    void toVO_shouldMapCodeNameAndType() {
        GoodsTagVO vo = GoodsTagEnum.DELIVER_WITHIN_48H.toVO();

        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), vo.getCode());
        assertEquals("48小时发货", vo.getName());
        assertEquals(GoodsTagEnum.Type.SERVICE.getCode(), vo.getType());
    }
}
