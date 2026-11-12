package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SkuDO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * SKU 列表筛选条件测试
 *
 * <p>只校验 {@code SkuDAO.getLw} 拼出的 SQL 片段, 不连库</p>
 *
 * @author KC
 */
@DisplayName("SKU 列表筛选条件")
class SkuDAOFilterTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SkuExpandVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SkuSaleAttributeVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, SkuDO.class);
    }

    /**
     * 只跑接口 default 方法, 抽象 Mapper 方法由 Mockito 兜住
     *
     * @return DAO 代理
     */
    private SkuDAO dao() {
        return mock(SkuDAO.class, CALLS_REAL_METHODS);
    }

    /**
     * 构造分页查询
     *
     * @return 查询对象
     */
    private SkuQuery query() {
        SkuQuery query = new SkuQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        return query;
    }

    /**
     * 取小写 SQL 条件片段
     *
     * @param wrapper 条件包装器
     * @return 小写 SQL
     */
    private String sql(LambdaQueryWrapper<SkuDO> wrapper) {
        return wrapper.getCustomSqlSegment().toLowerCase();
    }

    @Test
    @DisplayName("外部SKU集合: 拼 out_sku_id in 条件")
    void getLw_outSkuIdList_shouldEmitCondition() {
        SkuQuery query = query();
        query.setOutSkuIdList(List.of("4676630265118301171", "5153100808156102834"));

        String sql = sql(dao().getLw(query));

        assertTrue(sql.contains("out_sku_id"), "应按外部 SKU 过滤, 实际: " + sql);
        assertTrue(sql.contains("in"), "外部 SKU 集合应拼 in 条件, 实际: " + sql);
    }

    @Test
    @DisplayName("外部SKU集合为空: 不拼 out_sku_id 条件")
    void getLw_emptyOutSkuIdList_shouldNotEmitCondition() {
        SkuQuery query = query();
        query.setOutSkuIdList(List.of());

        String sql = sql(dao().getLw(query));

        assertFalse(sql.contains("out_sku_id"), "空集合不应拼条件, 实际: " + sql);
    }

    @Test
    @DisplayName("外部商品编码: 拼 item_code 等值条件")
    void getLw_itemCode_shouldEmitExactCondition() {
        SkuQuery query = query();
        query.setItemCode("MERCHANT-001");

        LambdaQueryWrapper<SkuDO> wrapper = dao().getLw(query);
        String sql = sql(wrapper);

        assertTrue(sql.contains("item_code ="), "应按外部商品编码精确过滤, 实际: " + sql);
        assertTrue(wrapper.getParamNameValuePairs().containsValue("MERCHANT-001"),
                "编码参数应绑定到查询, 实际: " + wrapper.getParamNameValuePairs());
    }

    @Test
    @DisplayName("外部商品编码为空白: 不拼 item_code 条件")
    void getLw_blankItemCode_shouldNotEmitCondition() {
        SkuQuery query = query();
        query.setItemCode(" ");

        String sql = sql(dao().getLw(query));

        assertFalse(sql.contains("item_code"), "空白编码不应拼条件, 实际: " + sql);
    }
}
