package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 生成视频自动转存商品短视频素材的行为回归
 */
class MaterialAiVideoImportTest {

    private static final Long ACCOUNT_ID = 7L;
    private static final Long SPU_ID = 9L;
    private static final Long MATERIAL_ID = 33L;
    private static final String TASK_NO = "task-1";
    private static final String URL = "https://cdn/ai/video/task-1/0/video.mp4";
    private static final Integer DURATION_MS = 15000;

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final MaterialFileApi fileApi = mock(MaterialFileApi.class);
    private final MaterialProperties materialProperties = new MaterialProperties();

    private final MaterialDomain domain = new MaterialDomain(repository, fileApi,
            relations, spuInfoApi, mock(ProjectRepository.class), materialProperties);

    @BeforeEach
    void ownSpu() {
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(SPU_ID);
        spu.setAccountId(ACCOUNT_ID);
        lenient().when(spuInfoApi.listByIds(List.of(SPU_ID))).thenReturn(List.of(spu));
    }

    @Test
    void importsAiVideoAsSpuVideoAndBindsSpu() {
        when(fileApi.verify(URL)).thenReturn(new MaterialFileMeta("ai/video/task-1/0/video.mp4", 900L, "video/mp4"));
        when(repository.existsUrls(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, List.of(URL))).thenReturn(List.of());
        when(repository.listDisplayNames(ACCOUNT_ID)).thenReturn(List.of());
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO material = invocation.getArgument(0);
            material.setId(MATERIAL_ID);
            return MATERIAL_ID;
        });
        MaterialDTO stored = material(MATERIAL_ID);
        when(repository.listByIdsForUpdate(ACCOUNT_ID, List.of(MATERIAL_ID))).thenReturn(List.of(stored));
        when(relations.listByBiz(MaterialEnum.BizType.SPU_VIDEO, SPU_ID)).thenReturn(List.of());

        domain.importAiSpuVideo(ACCOUNT_ID, SPU_ID, TASK_NO, URL, DURATION_MS);

        ArgumentCaptor<MaterialDTO> saved = ArgumentCaptor.forClass(MaterialDTO.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getMediaType()).isEqualTo(MaterialEnum.MediaType.VIDEO);
        assertThat(saved.getValue().getSource()).isEqualTo(MaterialEnum.Source.AI);
        assertThat(saved.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(saved.getValue().getSourceBizNo()).isEqualTo(TASK_NO);
        assertThat(saved.getValue().getUrl()).isEqualTo(URL);
        assertThat(saved.getValue().getDurationMs()).isEqualTo(DURATION_MS);
        assertThat(saved.getValue().getName()).isEqualTo("AI视频-" + TASK_NO);

        ArgumentCaptor<List<MaterialRelationDTO>> bound = ArgumentCaptor.forClass(List.class);
        verify(relations).insertBatch(bound.capture());
        assertThat(bound.getValue()).hasSize(1);
        assertThat(bound.getValue().get(0).getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(bound.getValue().get(0).getBizId()).isEqualTo(SPU_ID);
        assertThat(bound.getValue().get(0).getType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
    }

    @Test
    void reusesExistingSpuVideoWithSameUrlAndAppendsRelation() {
        when(fileApi.verify(URL)).thenReturn(new MaterialFileMeta("ai/video/task-1/0/video.mp4", 900L, "video/mp4"));
        when(repository.existsUrls(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, List.of(URL))).thenReturn(List.of(URL));
        when(repository.listDisplayNames(ACCOUNT_ID)).thenReturn(List.of());
        MaterialDTO existing = material(44L);
        when(repository.findByUrl(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, URL)).thenReturn(existing);
        when(repository.listByIdsForUpdate(ACCOUNT_ID, List.of(44L))).thenReturn(List.of(existing));
        when(relations.listByBiz(MaterialEnum.BizType.SPU_VIDEO, SPU_ID)).thenReturn(List.of());

        domain.importAiSpuVideo(ACCOUNT_ID, SPU_ID, TASK_NO, URL, DURATION_MS);

        verify(repository, never()).save(any());
        ArgumentCaptor<List<MaterialRelationDTO>> bound = ArgumentCaptor.forClass(List.class);
        verify(relations).insertBatch(bound.capture());
        assertThat(bound.getValue()).extracting(MaterialRelationDTO::getMaterialId).containsExactly(44L);
    }

    @Test
    void existingRelationIsNotDuplicated() {
        when(fileApi.verify(URL)).thenReturn(new MaterialFileMeta("ai/video/task-1/0/video.mp4", 900L, "video/mp4"));
        when(repository.existsUrls(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, List.of(URL))).thenReturn(List.of(URL));
        when(repository.listDisplayNames(ACCOUNT_ID)).thenReturn(List.of());
        MaterialDTO existing = material(44L);
        when(repository.findByUrl(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, URL)).thenReturn(existing);
        when(repository.listByIdsForUpdate(ACCOUNT_ID, List.of(44L))).thenReturn(List.of(existing));
        when(relations.listByBiz(MaterialEnum.BizType.SPU_VIDEO, SPU_ID)).thenReturn(List.of(
                MaterialRelationDTO.builder().materialId(44L).bizId(SPU_ID).type(MaterialEnum.BizType.SPU_VIDEO).sort(0).build()));

        domain.importAiSpuVideo(ACCOUNT_ID, SPU_ID, TASK_NO, URL, DURATION_MS);

        verify(repository, never()).save(any());
        verify(relations).insertBatch(List.of());
    }

    @Test
    void materialValidationFailureIsPropagatedWithoutRelationWrite() {
        when(fileApi.verify(URL)).thenReturn(new MaterialFileMeta("ai/video/task-1/0/video.mp4",
                60L * 1024 * 1024, "video/mp4"));
        when(repository.existsUrls(ACCOUNT_ID, MaterialEnum.BizType.SPU_VIDEO, List.of(URL))).thenReturn(List.of());
        when(repository.listDisplayNames(ACCOUNT_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> domain.importAiSpuVideo(ACCOUNT_ID, SPU_ID, TASK_NO, URL, DURATION_MS))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("单个视频不能超过");
        verify(repository, never()).save(any());
        verify(relations, never()).insertBatch(any());
    }

    private static MaterialDTO material(Long id) {
        return MaterialDTO.builder()
                .id(id)
                .accountId(ACCOUNT_ID)
                .mediaType(MaterialEnum.MediaType.VIDEO)
                .bizType(MaterialEnum.BizType.SPU_VIDEO)
                .url(URL)
                .build();
    }
}
