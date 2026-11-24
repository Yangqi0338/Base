package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateVideoVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
        PromptTemplateCreateReq req = validRequest();
        req.setSceneCodes(List.of(AiEnum.ModelSceneCode.SCENE, AiEnum.ModelSceneCode.MAIN_IMAGE_SET));
        req.setImageUrls(List.of("https://cdn.example.com/a.png", "https://cdn.example.com/b.png"));
        req.setVideos(List.of(video("https://cdn.example.com/a.mp4", "https://cdn.example.com/a.jpg")));
        when(repository.insert(any(PromptTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).insert(captor.capture());
        PromptTemplateDTO saved = captor.getValue();
        assertEquals(List.of(AiEnum.ModelSceneCode.SCENE, AiEnum.ModelSceneCode.MAIN_IMAGE_SET),
                saved.getSceneCodes());
        assertEquals(AiEnum.PromptCategory.PRODUCT_DEMO, saved.getCategory());
        assertEquals("商品展示", saved.getName());
        assertEquals("多角度展示商品", saved.getSubtitle());
        assertEquals(List.of("https://cdn.example.com/a.png", "https://cdn.example.com/b.png"),
                saved.getImageUrls());
        assertEquals("https://cdn.example.com/a.mp4", saved.getVideos().getFirst().getUrl());
        assertEquals("https://cdn.example.com/a.jpg", saved.getVideos().getFirst().getCoverUrl());
        assertEquals(CommonEnum.YesOrNo.NO, saved.getStatus());
        verify(repository).deleteScenesByTemplateId(42L);
        verify(repository).insertScene(42L, "SCENE");
        verify(repository).insertScene(42L, "MAIN_IMAGE_SET");
    }

    @Test
    void saveNormalizesMissingMaterialsToEmptyLists() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        when(repository.insert(any(PromptTemplateDTO.class))).thenReturn(42L);

        domain.save(validRequest());

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).insert(captor.capture());
        assertTrue(captor.getValue().getImageUrls().isEmpty());
        assertTrue(captor.getValue().getVideos().isEmpty());
    }

    @Test
    void pageConvertsSceneCodeEnumToStoredCode() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateQuery query = new PromptTemplateQuery();
        query.setSceneCode(AiEnum.ModelSceneCode.SCENE);
        Page<PromptTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of());
        when(repository.findTemplateIdsBySceneCode("SCENE")).thenReturn(List.of());
        when(repository.page(query)).thenReturn(stored);

        domain.page(query);

        verify(repository).findTemplateIdsBySceneCode("SCENE");
        assertTrue(query.getIdList().isEmpty());
    }

    @Test
    void updateKeepsTemplateCodeAndIncrementsVersion() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = validRequest();
        req.setId(42L);
        when(repository.findById(42L)).thenReturn(PromptTemplateDTO.builder()
                .id(42L).templateCode("HOME").version(3).build());

        assertEquals(42L, domain.save(req));

        ArgumentCaptor<PromptTemplateDTO> captor = ArgumentCaptor.forClass(PromptTemplateDTO.class);
        verify(repository).update(captor.capture());
        assertEquals(4, captor.getValue().getVersion());
        assertEquals(AiEnum.PromptCategory.PRODUCT_DEMO, captor.getValue().getCategory());
        assertEquals("多角度展示商品", captor.getValue().getSubtitle());
        verify(repository).deleteScenesByTemplateId(42L);
    }

    @Test
    void updateRejectsChangedTemplateCode() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = validRequest();
        req.setId(42L);
        req.setTemplateCode("OTHER");
        when(repository.findById(42L)).thenReturn(PromptTemplateDTO.builder()
                .id(42L).templateCode("HOME").version(3).build());

        assertThrows(BusinessException.class, () -> domain.save(req));
        verify(repository, never()).update(any(PromptTemplateDTO.class));
    }

    @Test
    void recommendReturnsAllEnabledTemplatesFromRepository() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateDTO home = PromptTemplateDTO.builder()
                .id(1L)
                .category(AiEnum.PromptCategory.PRODUCT_DEMO)
                .name("商品展示")
                .subtitle("多角度展示商品")
                .content("家居")
                .imageUrls(List.of("https://cdn.example.com/a.png"))
                .videos(List.of(video("https://cdn.example.com/a.mp4", null)))
                .status(CommonEnum.YesOrNo.YES)
                .build();
        PromptTemplateDTO outdoor = PromptTemplateDTO.builder()
                .id(2L)
                .category(AiEnum.PromptCategory.STORY_DRAMA)
                .name("户外使用")
                .subtitle("户外场景演绎")
                .content("户外")
                .build();
        when(repository.findTemplateIdsBySceneCode("SCENE")).thenReturn(List.of(1L, 2L));
        when(repository.findEnabledByIds(List.of(1L, 2L), null)).thenReturn(List.of(home, outdoor));
        when(repository.findSceneCodesByTemplateIds(List.of(1L, 2L))).thenReturn(Map.of());

        List<PromptTemplateRes> result = domain.recommend(
                new PromptTemplateRecommendQuery(AiEnum.ModelSceneCode.SCENE, null));

        assertEquals(2, result.size());
        assertEquals("商品展示", result.getFirst().getName());
        assertEquals(AiEnum.PromptCategory.PRODUCT_DEMO, result.getFirst().getCategory());
        assertEquals("多角度展示商品", result.getFirst().getSubtitle());
        assertEquals(List.of("https://cdn.example.com/a.png"), result.getFirst().getImageUrls());
        assertEquals("https://cdn.example.com/a.mp4", result.getFirst().getVideos().getFirst().getUrl());
        assertNull(result.getFirst().getVideos().getFirst().getCoverUrl());
        assertEquals(CommonEnum.YesOrNo.YES, result.getFirst().getStatus());
        assertEquals(AiEnum.PromptCategory.STORY_DRAMA, result.get(1).getCategory());
        assertTrue(result.get(1).getImageUrls().isEmpty());
        assertTrue(result.get(1).getVideos().isEmpty());
    }

    @Test
    void recommendPassesOptionalCategoryToRepository() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateRecommendQuery query = new PromptTemplateRecommendQuery(
                AiEnum.ModelSceneCode.SCENE, AiEnum.PromptCategory.STORY_DRAMA);
        when(repository.findTemplateIdsBySceneCode("SCENE")).thenReturn(List.of(1L));
        when(repository.findEnabledByIds(List.of(1L), AiEnum.PromptCategory.STORY_DRAMA))
                .thenReturn(List.of());

        assertTrue(domain.recommend(query).isEmpty());

        verify(repository).findEnabledByIds(List.of(1L), AiEnum.PromptCategory.STORY_DRAMA);
    }

    @Test
    void saveAllowsMixedImageAndVideoScenes() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateCreateReq req = validRequest();
        req.setTemplateCode("MIXED_HOME");
        req.setSceneCodes(List.of(AiEnum.ModelSceneCode.SCENE, AiEnum.ModelSceneCode.VIDEO_GENERATE));
        when(repository.insert(any(PromptTemplateDTO.class))).thenReturn(42L);

        assertEquals(42L, domain.save(req));

        verify(repository).insertScene(42L, "SCENE");
        verify(repository).insertScene(42L, "VIDEO_GENERATE");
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
        PromptTemplateDTO dto = PromptTemplateDTO.builder()
                .id(42L)
                .category(AiEnum.PromptCategory.EXPERIENCE_TEST)
                .name("使用教程")
                .subtitle("分步骤演示商品的使用方法")
                .content("生成白底商品图")
                .imageUrls(List.of("https://cdn.example.com/a.png"))
                .videos(List.of(video("https://cdn.example.com/a.mp4", "https://cdn.example.com/a.jpg")))
                .status(CommonEnum.YesOrNo.YES)
                .build();
        Page<PromptTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of(dto));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);
        when(repository.findSceneCodesByTemplateIds(List.of(42L))).thenReturn(Map.of(42L, List.of("SCENE")));

        Page<PromptTemplateRes> result = domain.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("生成白底商品图", result.getRecords().getFirst().getContent());
        assertEquals(List.of(AiEnum.ModelSceneCode.SCENE), result.getRecords().getFirst().getSceneCodes());
        assertEquals(AiEnum.PromptCategory.EXPERIENCE_TEST, result.getRecords().getFirst().getCategory());
        assertEquals("使用教程", result.getRecords().getFirst().getName());
        assertEquals("分步骤演示商品的使用方法", result.getRecords().getFirst().getSubtitle());
        assertEquals(List.of("https://cdn.example.com/a.png"), result.getRecords().getFirst().getImageUrls());
        assertEquals("https://cdn.example.com/a.jpg",
                result.getRecords().getFirst().getVideos().getFirst().getCoverUrl());
        assertEquals(CommonEnum.YesOrNo.YES, result.getRecords().getFirst().getStatus());
    }

    @Test
    void pageNormalizesLegacyMissingMaterialsToEmptyLists() {
        PromptTemplateRepository repository = mock(PromptTemplateRepository.class);
        PromptTemplateDomain domain = new PromptTemplateDomain(repository);
        PromptTemplateQuery query = new PromptTemplateQuery();
        Page<PromptTemplateDTO> stored = new Page<>(1, 10);
        stored.setRecords(List.of(PromptTemplateDTO.builder().id(42L).content("存量模板").build()));
        stored.setTotal(1);
        when(repository.page(query)).thenReturn(stored);
        when(repository.findSceneCodesByTemplateIds(List.of(42L))).thenReturn(Map.of());

        Page<PromptTemplateRes> result = domain.page(query);

        assertTrue(result.getRecords().getFirst().getImageUrls().isEmpty());
        assertTrue(result.getRecords().getFirst().getVideos().isEmpty());
    }

    private static PromptTemplateCreateReq validRequest() {
        PromptTemplateCreateReq req = new PromptTemplateCreateReq();
        req.setTemplateCode("HOME");
        req.setSceneCodes(List.of(AiEnum.ModelSceneCode.SCENE));
        req.setCategory(AiEnum.PromptCategory.PRODUCT_DEMO);
        req.setName("商品展示");
        req.setSubtitle("多角度展示商品");
        req.setContent("商品置于家居环境");
        return req;
    }

    private static PromptTemplateVideoVO video(String url, String coverUrl) {
        PromptTemplateVideoVO video = new PromptTemplateVideoVO();
        video.setUrl(url);
        video.setCoverUrl(coverUrl);
        return video;
    }
}
