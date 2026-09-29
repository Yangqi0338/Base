package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateStatusReq;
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

class ContentTemplateDomainTest {

    @Test
    void saveAssociatesMultipleImageScenesAndDefaultsToDisabled() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplateCreateReq req = new ContentTemplateCreateReq(null, "HOME", "IMAGE_PROMPT",
                List.of("SCENE", "SUIT"), "家居生活", "商品置于家居环境", null, null);
        when(repository.save(any(ContentTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<ContentTemplateDTO> captor = ArgumentCaptor.forClass(ContentTemplateDTO.class);
        verify(repository).save(captor.capture());
        assertEquals(List.of("SCENE", "SUIT"), captor.getValue().getSceneCodes());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    void recommendReturnsAllEnabledTemplatesFromRepository() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplateDTO home = ContentTemplateDTO.builder().id(1L).name("家居生活").content("家居").build();
        ContentTemplateDTO outdoor = ContentTemplateDTO.builder().id(2L).name("户外使用").content("户外").build();
        when(repository.findRecommendations("IMAGE_PROMPT", "SCENE")).thenReturn(List.of(home, outdoor));

        List<ContentTemplateRes> result = domain.recommend(new ContentTemplateRecommendQuery("IMAGE_PROMPT", "SCENE"));

        assertEquals(2, result.size());
        assertEquals("家居生活", result.getFirst().getName());
        assertEquals("户外使用", result.get(1).getName());
    }

    @Test
    void rejectsVideoTemplateAssociatedWithImageScene() {
        ContentTemplateDomain domain = new ContentTemplateDomain(mock(ContentTemplateRepository.class));
        ContentTemplateCreateReq req = new ContentTemplateCreateReq(null, "VIDEO_HOME", "VIDEO_PROMPT",
                List.of("SCENE"), "家居生活", "视频提示词", null, null);

        assertThrows(BusinessException.class, () -> domain.save(req));
    }

    @Test
    void statusAndDeleteTargetOnlySelectedTemplate() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplateStatusReq req = new ContentTemplateStatusReq(42L);

        domain.enable(req);
        domain.disable(req);
        domain.delete(req);

        verify(repository).updateStatus(42L, 1);
        verify(repository).updateStatus(42L, 0);
        verify(repository).delete(42L);
    }

    @Test
    void pageReturnsStoredTemplateContent() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplatePageQuery query = new ContentTemplatePageQuery();
        ContentTemplateDTO dto = ContentTemplateDTO.builder().id(42L).content("生成白底商品图").build();
        Page<ContentTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of(dto));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);

        Page<ContentTemplateRes> result = domain.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("生成白底商品图", result.getRecords().getFirst().getContent());
    }
}
