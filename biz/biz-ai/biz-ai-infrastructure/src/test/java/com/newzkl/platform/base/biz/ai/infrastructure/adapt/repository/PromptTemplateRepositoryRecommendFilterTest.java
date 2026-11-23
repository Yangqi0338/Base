package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 推荐模板分类筛选测试
 *
 * <p>只校验仓储拼出的分类筛选片段, 不连库</p>
 */
class PromptTemplateRepositoryRecommendFilterTest {

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(List.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "test"), PromptTemplateDO.class);
    }

    @Test
    void filtersByCategoryWhenProvided() {
        PromptTemplateDAO dao = dao();

        repository(dao).findByTypeAndIds("VIDEO_PROMPT", List.of(1L), AiEnum.PromptCategory.STORY_DRAMA);

        assertTrue(capturedSql(dao).contains("category ="), "应按提示词分类筛选, 实际: " + capturedSql(dao));
    }

    @Test
    void ignoresCategoryWhenMissing() {
        PromptTemplateDAO dao = dao();

        repository(dao).findByTypeAndIds("VIDEO_PROMPT", List.of(1L), null);

        assertFalse(capturedSql(dao).contains("category"), "未传分类不应追加条件, 实际: " + capturedSql(dao));
    }

    private PromptTemplateRepositoryImpl repository(PromptTemplateDAO dao) {
        return new PromptTemplateRepositoryImpl(dao, mock(PromptTemplateSceneDAO.class));
    }

    private PromptTemplateDAO dao() {
        PromptTemplateDAO dao = mock(PromptTemplateDAO.class);
        when(dao.selectList(any(Wrapper.class))).thenReturn(List.of());
        return dao;
    }

    private String capturedSql(PromptTemplateDAO dao) {
        ArgumentCaptor<Wrapper<PromptTemplateDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(dao).selectList(captor.capture());
        return captor.getValue().getCustomSqlSegment().toLowerCase();
    }
}
