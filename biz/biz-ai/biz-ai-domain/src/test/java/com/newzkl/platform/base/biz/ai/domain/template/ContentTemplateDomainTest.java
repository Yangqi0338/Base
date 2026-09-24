package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ContentTemplateDomainTest {

    @Test
    void createUsesSingleCategoryAndDisabledDefaults() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplateCreateReq req = new ContentTemplateCreateReq(
                "IMAGE_WHITE_BG", "IMAGE_PROMPT", null, "白底图", "生成白底商品图", null, null);
        when(repository.save(any(ContentTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.create(req));

        ArgumentCaptor<ContentTemplateDTO> captor = ArgumentCaptor.forClass(ContentTemplateDTO.class);
        verify(repository).save(captor.capture());
        assertEquals("GENERAL", captor.getValue().getCategory());
        assertEquals(0, captor.getValue().getStatus());
        assertEquals(0, captor.getValue().getSort());
    }

    @Test
    void pageReturnsStoredTemplateContent() {
        ContentTemplateRepository repository = mock(ContentTemplateRepository.class);
        ContentTemplateDomain domain = new ContentTemplateDomain(repository);
        ContentTemplatePageQuery query = new ContentTemplatePageQuery();
        ContentTemplateDTO dto = new ContentTemplateDTO();
        dto.setId(42L);
        dto.setContent("生成白底商品图");
        Page<ContentTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(java.util.List.of(dto));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);

        Page<ContentTemplateRes> result = domain.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("生成白底商品图", result.getRecords().getFirst().getContent());
    }
}
