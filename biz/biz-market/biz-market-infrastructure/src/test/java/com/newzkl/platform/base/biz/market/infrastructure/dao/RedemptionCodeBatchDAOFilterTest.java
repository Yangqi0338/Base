package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.RedemptionCodeBatchDO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 兑换码批次关联词查询测试
 *
 * <p>只校验 {@code getLw} 拼出的关联词筛选片段, 不连库</p>
 */
@DisplayName("兑换码批次关联词查询")
class RedemptionCodeBatchDAOFilterTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), RedemptionCodeBatchDO.class);
    }

    @Test
    @DisplayName("关联词按模糊条件筛选")
    void shouldFilterByAssociationWordFuzzy() {
        RedemptionCodeBatchQuery query = new RedemptionCodeBatchQuery();
        query.setAssociationWord("客户A");

        String sql = segment(query);

        assertTrue(sql.contains("association_word like"), "应按关联词模糊筛选, 实际: " + sql);
    }

    @Test
    @DisplayName("关联词为空不追加筛选条件")
    void shouldIgnoreBlankAssociationWord() {
        String sql = segment(new RedemptionCodeBatchQuery());

        assertFalse(sql.contains("association_word"), "空关联词不应追加条件, 实际: " + sql);
    }

    @Test
    @DisplayName("空白关联词不追加筛选条件")
    void shouldIgnoreWhitespaceAssociationWord() {
        RedemptionCodeBatchQuery query = new RedemptionCodeBatchQuery();
        query.setAssociationWord("  ");

        String sql = segment(query);

        assertFalse(sql.contains("association_word"), "空白关联词不应追加条件, 实际: " + sql);
    }

    private String segment(RedemptionCodeBatchQuery query) {
        return dao().getLw(query).getCustomSqlSegment().toLowerCase();
    }

    private RedemptionCodeBatchDAO dao() {
        return mock(RedemptionCodeBatchDAO.class, CALLS_REAL_METHODS);
    }
}
