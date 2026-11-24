package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 提示词模板查询链路状态映射测试
 */
class PromptTemplateRepositoryStatusTest {

    @Test
    void pageKeepsStatusEnumValue() {
        PromptTemplateDAO dao = mock(PromptTemplateDAO.class);
        when(dao.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(PromptTemplateDO.class));
        when(dao.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<PromptTemplateDO> page = invocation.getArgument(0);
            page.setRecords(List.of(entity(1L, CommonEnum.YesOrNo.YES), entity(2L, CommonEnum.YesOrNo.NO)));
            page.setTotal(2);
            return page;
        });
        PromptTemplateRepositoryImpl repository = new PromptTemplateRepositoryImpl(
                dao, mock(PromptTemplateSceneDAO.class));

        Page<PromptTemplateDTO> result = repository.page(new PromptTemplateQuery());

        assertEquals(CommonEnum.YesOrNo.YES, result.getRecords().getFirst().getStatus());
        assertEquals(CommonEnum.YesOrNo.NO, result.getRecords().get(1).getStatus());
    }

    private PromptTemplateDO entity(Long id, CommonEnum.YesOrNo status) {
        PromptTemplateDO entity = new PromptTemplateDO();
        entity.setId(id);
        entity.setStatus(status);
        return entity;
    }
}
