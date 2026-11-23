package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 提示词模板查询条件测试
 *
 * <p>只校验 {@code getLw} 拼出的分类筛选片段, 不连库</p>
 */
class PromptTemplateDAOFilterTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(List.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), PromptTemplateDO.class);
    }

    @Test
    void filtersByCategory() {
        PromptTemplateQuery query = new PromptTemplateQuery();
        query.setCategory(AiEnum.PromptCategory.STORY_DRAMA);

        String sql = dao().getLw(query).getCustomSqlSegment().toLowerCase();

        assertTrue(sql.contains("category ="), "应按提示词分类筛选, 实际: " + sql);
    }

    @Test
    void ignoresMissingCategory() {
        String sql = dao().getLw(new PromptTemplateQuery()).getCustomSqlSegment().toLowerCase();

        assertFalse(sql.contains("category"), "未传分类不应追加条件, 实际: " + sql);
    }

    private PromptTemplateDAO dao() {
        return mock(PromptTemplateDAO.class, CALLS_REAL_METHODS);
    }
}
