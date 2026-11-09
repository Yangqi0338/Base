package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PromptTemplateDomainTest {

    @Test
    void saveAssociatesMultipleImageScenesAndDefaultsToDisabled() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = new PromptTemplateCreateReq(null, "HOME", "IMAGE_PROMPT",
                List.of("SCENE", "MAIN_IMAGE_SET"), "家居生活", "商品置于家居环境", null, null);
        when(repository.insert(any(PromptTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).insert(captor.capture());
        assertEquals(List.of("SCENE", "MAIN_IMAGE_SET"), captor.getValue().getSceneCodes());
        assertEquals(0, captor.getValue().getStatus());
        verify(repository).deleteScenesByTemplateId(42L);
        verify(repository).insertScene(42L, "SCENE");
        verify(repository).insertScene(42L, "MAIN_IMAGE_SET");
    }

    @Test
    void updateKeepsTemplateCodeAndIncrementsVersion() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = new PromptTemplateCreateReq(42L, "HOME", "IMAGE_PROMPT",
                List.of("SCENE"), "家居生活", "商品置于家居环境", null, null);
        when(repository.findById(42L)).thenReturn(PromptTemplateDTO.builder()
                .id(42L).templateCode("HOME").version(3).build());

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).update(captor.capture());
        assertEquals(4, captor.getValue().getVersion());
        verify(repository).deleteScenesByTemplateId(42L);
    }

    @Test
    void updateRejectsChangedTemplateCode() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = new PromptTemplateCreateReq(42L, "OTHER", "IMAGE_PROMPT",
                List.of("SCENE"), "家居生活", "商品置于家居环境", null, null);
        when(repository.findById(42L)).thenReturn(PromptTemplateDTO.builder()
                .id(42L).templateCode("HOME").version(3).build());

        assertThrows(BusinessException.class, () -> domain.save(req));
        verify(repository, never()).update(any(PromptTemplateDTO.class));
    }

    @Test
    void recommendReturnsAllEnabledTemplatesFromRepository() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateDTO home = PromptTemplateDTO.builder().id(1L).name("家居生活").content("家居").build();
        PromptTemplateDTO outdoor = PromptTemplateDTO.builder().id(2L).name("户外使用").content("户外").build();
        when(repository.findTemplateIdsBySceneCode("SCENE")).thenReturn(List.of(1L, 2L));
        when(repository.findByTypeAndIds("IMAGE_PROMPT", List.of(1L, 2L))).thenReturn(List.of(home, outdoor));
        when(repository.findSceneCodesByTemplateIds(List.of(1L, 2L))).thenReturn(Map.of());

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

        verify(repository).updateStatus(42L, CommonEnum.YesOrNo.YES);
        verify(repository).updateStatus(42L, CommonEnum.YesOrNo.NO);
        verify(repository).deleteById(42L);
        verify(repository).deleteScenesByTemplateId(42L);
    }

    @Test
    void pageReturnsStoredTemplateContent() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateQuery query = new PromptTemplateQuery();
        PromptTemplateDTO dto = PromptTemplateDTO.builder().id(42L).content("生成白底商品图").build();
        Page<PromptTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of(dto));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);
        when(repository.findSceneCodesByTemplateIds(List.of(42L))).thenReturn(Map.of(42L, List.of("SCENE")));

        Page<PromptTemplateRes> result = domain.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("生成白底商品图", result.getRecords().getFirst().getContent());
        assertEquals(List.of("SCENE"), result.getRecords().getFirst().getSceneCodes());
    }
}
