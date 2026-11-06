package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.newzkl.platform.base.biz.content.model.query.ArticleCategoryQuery;
import com.newzkl.platform.base.biz.content.model.query.VideoCategoryQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 内容分类查询排序测试
 *
 * <p>锁默认排序项: 排序值升序后创建时间倒序, 由查询内部 SortField 枚举声明</p>
 *
 * @author KC
 */
@DisplayName("内容分类查询排序")
class CategoryQuerySortTest {

    private List<String> fields(List<QuerySupport.SortItem> items) {
        return items.stream().map(QuerySupport.SortItem::field).toList();
    }

    private List<String> modes(List<QuerySupport.SortItem> items) {
        return items.stream().map(QuerySupport.SortItem::mode).toList();
    }

    private ArticleCategoryQuery article() {
        ArticleCategoryQuery query = new ArticleCategoryQuery();
        query.setSortField(List.of("1", "2"));
        return query;
    }

    @Test
    @DisplayName("文章分类排序编码 1: sort ASC, create_time DESC")
    void articleCategory_shouldResolveDeclaredCode() {
        List<QuerySupport.SortItem> items = article().getSortItems();

        assertEquals(List.of("sort", "create_time"), fields(items));
        assertEquals(List.of("ASC", "DESC"), modes(items));
    }

    @Test
    @DisplayName("视频分类排序编码 1: sort ASC, create_time DESC")
    void videoCategory_shouldResolveDeclaredCode() {
        VideoCategoryQuery query = new VideoCategoryQuery();
        query.setSortField(List.of("1", "2"));
        List<QuerySupport.SortItem> items = query.getSortItems();

        assertEquals(List.of("sort", "create_time"), fields(items));
        assertEquals(List.of("ASC", "DESC"), modes(items));
    }

    @Test
    @DisplayName("未传排序: 保持框架兜底 id DESC, 不额外加业务排序")
    void noSort_shouldFallBackToIdDesc() {
        List<QuerySupport.SortItem> items = new ArticleCategoryQuery().getSortItems();

        assertEquals("id", items.get(0).field());
        assertEquals("DESC", items.get(0).mode());
    }
}
