package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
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
 * SPU 列表筛选条件测试
 *
 * <p>只校验 {@code SpuDAO.getLw} 拼出的 SQL 片段, 不连库。锁定 P1 修复:</p>
 * <ol>
 *   <li>{@code goodsType} 原 DO 无列 → 筛选静默失效 (本任务补 {@code spu.goods_type} 列后接线);</li>
 *   <li>{@code accountName} 读侧富化字段, 原未接线 → 商品/审核列表「供应商名称」筛选无效;</li>
 *   <li>利润区间 (unit_price - sale_price) 原未接线;</li>
 *   <li>无排序时分页不稳定 → 补主键倒序兜底。</li>
 * </ol>
 *
 * @author KC
 */
@DisplayName("SPU 列表筛选条件")
class SpuDAOFilterTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // Money 列在纯单测下没有生产侧自动注册, 显式挂 TypeHandler 后才能构建 TableInfo
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        // expand 与 BaseDO.executor 为 @JsonSerializable JSON 列, 生产侧由 mpe 扩展注入 JacksonTypeHandler;
        // 纯单测无插件, 按属性类型兜底注册, 只为通过 ResultMapping 校验 (不执行 SQL)
        configuration.getTypeHandlerRegistry().register(SpuExpandVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, SpuDO.class);
    }

    /**
     * 只跑接口 default 方法, 抽象 Mapper 方法由 Mockito 兜住
     *
     * @return DAO 代理
     */
    private SpuDAO dao() {
        return mock(SpuDAO.class, CALLS_REAL_METHODS);
    }

    /**
     * 构造分页查询
     *
     * @return 查询对象
     */
    private SpuQuery query() {
        SpuQuery query = new SpuQuery();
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
    private String sql(LambdaQueryWrapper<SpuDO> wrapper) {
        return wrapper.getCustomSqlSegment().toLowerCase();
    }

    @Test
    @DisplayName("goodsType 有值: 拼接 goods_type 条件")
    void getLw_goodsType_shouldEmitCondition() {
        SpuQuery query = query();
        query.setGoodsType(0);

        String sql = sql(dao().getLw(query));

        assertTrue(sql.contains("goods_type"), "应拼接 goods_type 条件, 实际: " + sql);
    }

    @Test
    @DisplayName("accountName 有值: 按账号昵称子查询过滤")
    void getLw_accountName_shouldFilterByAccountNickname() {
        SpuQuery query = query();
        query.setAccountName("杭州");

        String sql = sql(dao().getLw(query));

        assertTrue(sql.contains("account_id in"), "应按 account_id 子查询过滤, 实际: " + sql);
        assertTrue(sql.contains("nickname"), "子查询应按 nickname 匹配, 实际: " + sql);
    }

    @Test
    @DisplayName("accountName 为空: 不拼账号子查询")
    void getLw_accountNameBlank_shouldNotEmitCondition() {
        SpuQuery query = query();

        assertFalse(sql(dao().getLw(query)).contains("nickname"));
    }

    @Test
    @DisplayName("利润区间: 按 unit_price - sale_price 计算")
    void getLw_profitRange_shouldEmitExpression() {
        SpuQuery query = query();
        query.setProfitStart(Money.of("10"));
        query.setProfitEnd(Money.of("20"));

        String sql = sql(dao().getLw(query));

        assertTrue(sql.contains("unit_price - sale_price"), "应按价差表达式过滤, 实际: " + sql);
        assertTrue(sql.contains(">=") && sql.contains("<="), "应同时拼上下界, 实际: " + sql);
    }

    @Test
    @DisplayName("未指定排序: 按主键倒序兜底, 保证翻页稳定")
    void getLw_withoutSort_shouldFallbackIdDesc() {
        String sql = sql(dao().getLw(query()));

        assertTrue(sql.contains("order by"), "应带默认排序, 实际: " + sql);
        assertTrue(sql.contains("id desc"), "默认排序应按主键倒序, 实际: " + sql);
    }

    @Test
    @DisplayName("指定排序: 尊重调用方排序, 不追加主键倒序")
    void getLw_withSort_shouldRespectCallerSort() {
        SpuQuery query = query();
        query.setSortField(List.of("create_time"));

        String sql = sql(dao().getLw(query));

        assertTrue(sql.contains("create_time"), "应使用调用方排序字段, 实际: " + sql);
        assertFalse(sql.contains("id desc"), "不应额外追加主键倒序, 实际: " + sql);
    }
}
