package com.newzkl.platform.base.biz.market.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 市场商品关系查询排序测试
 *
 * <p>只校验 {@code getLw} 拼出的排序片段, 不连库。锁三条排序契约:</p>
 * <ol>
 *   <li>默认按主键倒序且只拼一次 (原实现 timeSort 分支与统一解析重复拼 {@code id desc});</li>
 *   <li>未知排序编码被跳过, 不把原始值当列名拼进 SQL;</li>
 *   <li>排序项由查询内部 SortField 枚举解析, DAO 不再按维度字段手写排序。</li>
 * </ol>
 *
 * @author KC
 */
@DisplayName("市场商品关系查询排序")
class MarketRelationDAOSortTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     *
     * <p>JSON 列与 Money 的 TypeHandler 由 {@code MybatisPlusConfig} 在容器内注册,
     * 单测无容器需手工补齐, 否则 {@code autoResultMap} 构建结果映射时报
     * {@code No typehandler found for property expand}</p>
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(MarketRelationExpand.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), MarketRelationDO.class);
    }

    /**
     * 只跑接口的 default 方法, 抽象 Mapper 方法由 Mockito 兜住
     */
    private MarketRelationDAO dao() {
        return mock(MarketRelationDAO.class, CALLS_REAL_METHODS);
    }

    private MarketRelationQuery relationQuery() {
        MarketRelationQuery query = new MarketRelationQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        return query;
    }

    private String segment(MarketRelationQuery query) {
        return dao().getLw(query).getCustomSqlSegment().toLowerCase();
    }

    @Test
    @DisplayName("默认排序: 主键倒序且只拼一次")
    void defaultSort_shouldEmitIdDescOnce() {
        String sql = segment(relationQuery());

        assertTrue(sql.contains("order by"), "应带默认排序, 实际: " + sql);
        assertEquals("id desc", StrUtil.subAfter(sql, "order by", false).trim(),
                "默认排序只应有一个排序项, 实际: " + sql);
    }

    @Test
    @DisplayName("默认排序项取自查询内部 SortField 枚举声明")
    void sortItems_shouldResolveSingleDefault() {
        List<QuerySupport.SortItem> items = relationQuery().getSortItems();

        assertEquals(-1, MarketRelationQuery.SortField.DEFAULT.getCode(), "默认项编码约定为 -1");
        assertEquals(1, items.size(), "实际: " + items);
        assertEquals(MarketRelationQuery.SortField.DEFAULT.getField(), items.get(0).field());
        assertEquals(MarketRelationQuery.SortField.DEFAULT.getMode(), items.get(0).mode());
    }

    @Test
    @DisplayName("未知排序编码: 跳过且不把原始值拼成列名")
    void unknownSortCode_shouldNotEmitOrderBy() {
        MarketRelationQuery query = relationQuery();
        query.setSortField(List.of("9"));

        String sql = segment(query);

        assertFalse(sql.contains("order by"), "未知编码不应产出排序, 实际: " + sql);
    }
}
