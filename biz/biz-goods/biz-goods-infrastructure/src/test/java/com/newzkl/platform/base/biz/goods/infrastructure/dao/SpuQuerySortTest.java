package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SPU 查询排序编码测试
 *
 * <p>编码在内部查询声明, 方向也由枚举给出, 避免经 facade 转换后方向丢失</p>
 *
 * @author KC
 */
@DisplayName("SPU 查询排序编码")
class SpuQuerySortTest {

    private QuerySupport.SortItem single(String code, String... mode) {
        SpuQuery query = new SpuQuery();
        query.setSortField(List.of(code));
        if (mode.length > 0) {
            query.setSortMode(List.of(mode));
        }
        return query.getSortItems().get(0);
    }

    @Test
    @DisplayName("编码 1..5 解析为 SPU 列与声明方向")
    void codes_shouldResolveToColumnsWithDeclaredMode() {
        assertEquals("id", single("1").field());
        assertEquals("DESC", single("1").mode());
        assertEquals("sell_num", single("2").field());
        assertEquals("supply_price", single("3").field());
        assertEquals("ASC", single("3").mode());
        assertEquals("(unit_price - sale_price)", single("4").field());
        assertEquals("sale_price", single("5").field());
    }

    @Test
    @DisplayName("显式 sortMode 覆盖非固定方向编码")
    void explicitSortMode_shouldOverride() {
        assertEquals("ASC", single("2", "ASC").mode());
        assertEquals("ASC", single("3", "ASC").mode());
    }
}
