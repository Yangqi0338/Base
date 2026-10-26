package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PromptTemplateDomainTest {

    @Test
    void saveAssociatesMultipleImageScenesAndDefaultsToDisabled() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = new PromptTemplateCreateReq(null, "HOME", "IMAGE_PROMPT",
                List.of("SCENE", "MAIN_IMAGE_SET"), "家居生活", "商品置于家居环境", null, null);
        when(repository.save(any(PromptTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).save(captor.capture());
        assertEquals(List.of("SCENE", "MAIN_IMAGE_SET"), captor.getValue().getSceneCodes());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    void recommendReturnsAllEnabledTemplatesFromRepository() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateDTO home = PromptTemplateDTO.builder().id(1L).name("家居生活").content("家居").build();
        PromptTemplateDTO outdoor = PromptTemplateDTO.builder().id(2L).name("户外使用").content("户外").build();
        when(repository.findRecommendations("IMAGE_PROMPT", "SCENE")).thenReturn(List.of(home, outdoor));

        List<PromptTemplateRes> result = domain.recommend(new PromptTemplateRecommendQuery("IMAGE_PROMPT", "SCENE"));

        assertEquals(2, result.size());
        assertEquals("家居生活", result.getFirst().getName());
        assertEquals("户外使用", result.get(1).getName());
    }

    @Test
    void rejectsVideoTemplateAssociatedWithImageScene() {
        PromptTemplateDomain domain = new PromptTemplateDomain(mock(PromptTemplateRepository.class));
        PromptTemplateCreateReq req = new PromptTemplateCreateReq(null, "VIDEO_HOME", "VIDEO_PROMPT",
                List.of("SCENE"), "家居生活", "视频提示词", null, null);

        assertThrows(BusinessException.class, () -> domain.save(req));
    }

    @Test
    void statusAndDeleteTargetOnlySelectedTemplate() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateStatusReq req = new PromptTemplateStatusReq(42L);

        domain.enable(req);
        domain.disable(req);
        domain.delete(req);

        verify(repository).updateStatus(42L, 1);
        verify(repository).updateStatus(42L, 0);
        verify(repository).delete(42L);
    }

    @Test
    void pageReturnsStoredTemplateContent() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplatePageQuery query = new PromptTemplatePageQuery();
        PromptTemplateDTO dto = PromptTemplateDTO.builder().id(42L).content("生成白底商品图").build();
        Page<PromptTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of(dto));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);

        Page<PromptTemplateRes> result = domain.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("生成白底商品图", result.getRecords().getFirst().getContent());
    }
}
