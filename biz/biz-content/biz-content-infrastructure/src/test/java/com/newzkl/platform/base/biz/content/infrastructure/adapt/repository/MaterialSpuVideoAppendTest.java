package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.domain.material.MaterialRelationDomain;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 商品创建复用营销视频的业务回归
 */
class MaterialSpuVideoAppendTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final MaterialFileApi fileApi = mock(MaterialFileApi.class);
    private final MaterialProperties materialProperties = new MaterialProperties();
    private final MaterialRelationDomain relationDomain = new MaterialRelationDomain(relations, spuInfoApi);
    private final MaterialDomain domain = new MaterialDomain(repository, fileApi, relationDomain,
            relations, spuInfoApi, mock(ProjectRepository.class), materialProperties);

    @BeforeEach
    void ownSpu() {
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(9L);
        spu.setAccountId(7L);
        lenient().when(spuInfoApi.listByIds(List.of(9L))).thenReturn(List.of(spu));
    }

    @Test
    void shortVideoPreparationPreservesExistingBindingsAndMetadata() {
        MaterialDTO source = source(MaterialEnum.BizType.SPU_VIDEO);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));

        MaterialVideoVO video = domain.prepareSpuVideo(7L, 11L, null);

        assertThat(video.getId()).isEqualTo(11L);
        assertThat(video.getDurationMs()).isEqualTo(10000);
        verify(repository, never()).save(any());
        verifyNoInteractions(relations, spuInfoApi, fileApi);
    }

    @Test
    void ordinaryVideoCopiesAllMediaFieldsWithoutMutatingSource() {
        MaterialDTO source = source(null);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO copied = invocation.getArgument(0);
            copied.setId(22L);
            return 22L;
        });

        MaterialVideoVO result = domain.prepareSpuVideo(7L, 11L, null);

        ArgumentCaptor<MaterialDTO> saved = ArgumentCaptor.forClass(MaterialDTO.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue()).usingRecursiveComparison()
                .ignoringFields("id", "materialNo", "bizType", "createTime").isEqualTo(source);
        assertThat(saved.getValue().getMaterialNo()).isNotEqualTo(source.getMaterialNo());
        assertThat(saved.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(source.getBizType()).isNull();
        assertThat(source.getId()).isEqualTo(11L);
        assertThat(result.getId()).isEqualTo(22L);
        verify(relations, never()).deleteByMaterialId(any());
    }

    @Test
    void projectVideoReusesExistingShortVideoWithSameUrl() {
        MaterialDTO source = source(MaterialEnum.BizType.PROJECT_VIDEO);
        MaterialDTO target = source(MaterialEnum.BizType.SPU_VIDEO);
        target.setId(22L);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(repository.findByUrl(7L, MaterialEnum.BizType.SPU_VIDEO, source.getUrl())).thenReturn(target);

        assertThat(domain.prepareSpuVideo(7L, 11L, null).getId()).isEqualTo(22L);

        verify(repository, never()).save(any());
        verify(relations, never()).deleteByMaterialId(any());
    }

    @Test
    void concurrentCopyRecoversWinnerThroughCurrentRead() {
        MaterialDTO source = source(null);
        MaterialDTO target = source(MaterialEnum.BizType.SPU_VIDEO);
        target.setId(22L);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(repository.save(any())).thenThrow(new DuplicateKeyException("account_url"));
        when(repository.findByUrlForUpdate(7L, MaterialEnum.BizType.SPU_VIDEO, source.getUrl())).thenReturn(target);

        assertThat(domain.prepareSpuVideo(7L, 11L, null).getId()).isEqualTo(22L);
    }

    @Test
    void unrelatedUniqueViolationIsNotHidden() {
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source(null)));
        DuplicateKeyException failure = new DuplicateKeyException("material_no");
        when(repository.save(any())).thenThrow(failure);

        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, 11L, null)).isSameAs(failure);
        verifyNoInteractions(relations);
    }

    @Test
    void unknownOrForeignMaterialIsRejected() {
        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, 11L, null))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
        verifyNoInteractions(relations);
    }

    @Test
    void imageIsRejectedBeforeAnyWrite() {
        MaterialDTO source = source(null);
        source.setMediaType(MaterialEnum.MediaType.IMAGE);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));

        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, 11L, null))
                .isInstanceOf(BusinessException.class).hasMessage("素材必须为视频");
        verify(repository, never()).save(any());
        verifyNoInteractions(relations);
    }

    @Test
    void blankMediaPathIsRejectedBeforeAnyWrite() {
        MaterialDTO source = source(null);
        source.setUrl("  ");
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));

        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, 11L, null))
                .isInstanceOf(BusinessException.class).hasMessage("素材视频地址不能为空");
        verify(repository, never()).save(any());
        verifyNoInteractions(relations);
    }

    @Test
    void relationsAppendInInputOrderAndPreserveExistingBindings() {
        MaterialDTO first = source(MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO second = source(MaterialEnum.BizType.SPU_VIDEO);
        second.setId(22L);
        when(repository.listByIdsForUpdate(7L, List.of(22L, 11L))).thenReturn(List.of(first, second));
        when(relations.listByBiz(MaterialEnum.BizType.SPU_VIDEO, 9L)).thenReturn(List.of(
                MaterialRelationDTO.builder().materialId(99L).bizId(9L).sort(5).build()));

        domain.appendSpuVideoRelations(7L, 9L, List.of(22L, 11L, 22L));

        ArgumentCaptor<List<MaterialRelationDTO>> bound = ArgumentCaptor.forClass(List.class);
        verify(relations).insertBatch(bound.capture());
        assertThat(bound.getValue()).extracting(MaterialRelationDTO::getMaterialId).containsExactly(22L, 11L);
        assertThat(bound.getValue()).extracting(MaterialRelationDTO::getSort).containsExactly(6, 7);
        verify(relations, never()).deleteByMaterialId(any());
        verify(relations, never()).deleteByBiz(any(), any());
    }

    @Test
    void relationsRejectForeignSpuWithoutRemovingBindings() {
        when(repository.listByIdsForUpdate(7L, List.of(11L))).thenReturn(List.of(source(MaterialEnum.BizType.SPU_VIDEO)));
        when(spuInfoApi.listByIds(List.of(9L))).thenReturn(List.of());

        assertThatThrownBy(() -> domain.appendSpuVideoRelations(7L, 9L, List.of(11L)))
                .isInstanceOf(BusinessException.class).hasMessage("商品不存在或不属于当前账号");
        verifyNoInteractions(relations);
    }

    @Test
    void relationsRejectForeignOrWrongBusinessMaterials() {
        assertThatThrownBy(() -> domain.appendSpuVideoRelations(7L, 9L, List.of(11L)))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
        when(repository.listByIdsForUpdate(7L, List.of(11L))).thenReturn(List.of(source(null)));
        assertThatThrownBy(() -> domain.appendSpuVideoRelations(7L, 9L, List.of(11L)))
                .isInstanceOf(BusinessException.class).hasMessage("素材必须为商品短视频");
        verifyNoInteractions(relations);
    }

    @Test
    void repeatedBindingIsIdempotent() {
        when(repository.listByIdsForUpdate(7L, List.of(11L))).thenReturn(List.of(source(MaterialEnum.BizType.SPU_VIDEO)));
        when(relations.listByBiz(MaterialEnum.BizType.SPU_VIDEO, 9L)).thenReturn(List.of(
                MaterialRelationDTO.builder().materialId(11L).bizId(9L).sort(4).build()));

        domain.appendSpuVideoRelations(7L, 9L, List.of(11L));

        verify(relations).insertBatch(List.of());
        verify(relations, never()).deleteByMaterialId(any());
    }

    @Test
    void pathWithoutIdCreatesLocalShortVideoFromVerifiedMetadata() {
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 900L, "video/mp4"));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO created = invocation.getArgument(0);
            created.setId(33L);
            return 33L;
        });

        MaterialVideoVO video = appendWithUrl(null, "https://cdn/new.mp4");

        assertThat(video.getId()).isEqualTo(33L);
        ArgumentCaptor<MaterialDTO> saved = ArgumentCaptor.forClass(MaterialDTO.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(saved.getValue().getSource()).isEqualTo(MaterialEnum.Source.LOCAL);
        assertThat(saved.getValue().getFormat()).isEqualTo("mp4");
        assertThat(saved.getValue().getSizeBytes()).isEqualTo(900L);
        assertThat(saved.getValue().getName()).isEqualTo("new");
        assertThat(saved.getValue().getDurationMs()).isNull();
    }

    @Test
    void replacingShortVideoPathUpdatesSelectedMaterialAndClearsStaleMetadata() {
        MaterialDTO source = source(MaterialEnum.BizType.SPU_VIDEO);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 900L, "video/mp4"));
        when(repository.updateContent(any())).thenReturn(1);

        MaterialVideoVO video = appendWithUrl(11L, "https://cdn/new.mp4");

        assertThat(video.getId()).isEqualTo(11L);
        assertThat(video.getUrl()).isEqualTo("https://cdn/new.mp4");
        assertThat(source.getSizeBytes()).isEqualTo(900L);
        assertThat(source.getDurationMs()).isNull();
        assertThat(source.getCoverUrl()).isNull();
        assertThat(source.getWidth()).isNull();
        assertThat(source.getHeight()).isNull();
        verify(repository).updateContent(source);
        verify(repository, never()).save(any());
    }

    @Test
    void replacingShortVideoWithOccupiedUrlReusesTargetAndLeavesSource() {
        MaterialDTO source = source(MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO target = source(MaterialEnum.BizType.SPU_VIDEO);
        target.setId(33L);
        target.setUrl("https://cdn/new.mp4");
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(repository.findByUrl(7L, MaterialEnum.BizType.SPU_VIDEO, target.getUrl())).thenReturn(target);

        assertThat(appendWithUrl(11L, target.getUrl()).getId()).isEqualTo(33L);

        assertThat(source.getUrl()).isEqualTo("https://cdn/video.mp4");
        verify(repository, never()).updateContent(any());
        verify(repository, never()).save(any());
    }

    @Test
    void crossBusinessReplacementCopiesVerifiedPathAndPreservesSource() {
        MaterialDTO source = source(MaterialEnum.BizType.PROJECT_VIDEO);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 900L, "video/mp4"));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO created = invocation.getArgument(0);
            created.setId(33L);
            return 33L;
        });

        assertThat(appendWithUrl(11L, "https://cdn/new.mp4").getUrl()).isEqualTo("https://cdn/new.mp4");

        ArgumentCaptor<MaterialDTO> copied = ArgumentCaptor.forClass(MaterialDTO.class);
        verify(repository).save(copied.capture());
        assertThat(copied.getValue().getSource()).isEqualTo(MaterialEnum.Source.AI);
        assertThat(copied.getValue().getDurationMs()).isNull();
        assertThat(copied.getValue().getSizeBytes()).isEqualTo(900L);
        assertThat(source.getUrl()).isEqualTo("https://cdn/video.mp4");
        assertThat(source.getDurationMs()).isEqualTo(10000);
        verify(repository, never()).updateContent(any());
    }

    @Test
    void pathWithoutIdReusesExistingShortVideo() {
        MaterialDTO target = source(MaterialEnum.BizType.SPU_VIDEO);
        when(repository.findByUrl(7L, MaterialEnum.BizType.SPU_VIDEO, target.getUrl())).thenReturn(target);

        assertThat(appendWithUrl(null, target.getUrl()).getId()).isEqualTo(11L);

        verify(repository, never()).save(any());
    }

    @Test
    void sameShortVideoPathKeepsMediaMetadata() {
        MaterialDTO source = source(MaterialEnum.BizType.SPU_VIDEO);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));

        assertThat(appendWithUrl(11L, source.getUrl()).getDurationMs()).isEqualTo(10000);

        verifyNoInteractions(fileApi);
        verify(repository, never()).updateContent(any());
    }

    @Test
    void newVideoRequiresPath() {
        assertThatThrownBy(() -> appendWithUrl(null, "  "))
                .isInstanceOf(BusinessException.class).hasMessage("素材视频地址不能为空");
        verifyNoInteractions(fileApi, relations);
        verify(repository, never()).save(any());
    }

    @Test
    void newVideoRejectsNonMp4Media() {
        when(fileApi.verify("https://cdn/image.png"))
                .thenReturn(new MaterialFileMeta("image.png", 900L, "image/png"));

        assertThatThrownBy(() -> appendWithUrl(null, "https://cdn/image.png"))
                .isInstanceOf(BusinessException.class).hasMessage("视频格式仅支持 MP4");
        verifyNoInteractions(relations);
        verify(repository, never()).save(any());
    }

    @Test
    void newVideoRejectsOversizeVerifiedMediaBeforeSaving() {
        when(fileApi.verify("https://cdn/large.mp4"))
                .thenReturn(new MaterialFileMeta("large.mp4", 51L * 1024 * 1024, "video/mp4"));

        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, null, "https://cdn/large.mp4"))
                .isInstanceOf(BusinessException.class).hasMessage("单个视频不能超过 50MB");
        verify(repository, never()).save(any());
        verify(repository, never()).updateContent(any());
    }

    @Test
    void replacementUsesConfiguredVideoSizeLimitAndKeepsOriginalOnFailure() {
        materialProperties.setVideoMaxBytes(512L);
        MaterialDTO source = source(MaterialEnum.BizType.SPU_VIDEO);
        when(repository.listByIds(7L, List.of(11L))).thenReturn(List.of(source));
        when(fileApi.verify("https://cdn/replacement.mp4"))
                .thenReturn(new MaterialFileMeta("replacement.mp4", 1024L, "video/mp4"));

        assertThatThrownBy(() -> domain.prepareSpuVideo(7L, 11L, "https://cdn/replacement.mp4"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("单个视频不能超过");

        assertThat(source.getUrl()).isEqualTo("https://cdn/video.mp4");
        assertThat(source.getSizeBytes()).isEqualTo(512L);
        verify(repository, never()).updateContent(any());
        verify(repository, never()).save(any());
    }

    @Test
    void providedPathDoesNotBypassSourceOwnership() {
        assertThatThrownBy(() -> appendWithUrl(11L, "https://cdn/new.mp4"))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
        verifyNoInteractions(fileApi, relations);
        verify(repository, never()).save(any());
    }

    private MaterialVideoVO appendWithUrl(Long materialId, String url) {
        return domain.prepareSpuVideo(7L, materialId, url);
    }

    private MaterialDTO source(MaterialEnum.BizType bizType) {
        return MaterialDTO.builder().id(11L).materialNo("original").accountId(7L)
                .bizType(bizType).mediaType(MaterialEnum.MediaType.VIDEO).source(MaterialEnum.Source.AI)
                .sourceBizNo("ai-origin").url("https://cdn/video.mp4").name("video").format("mp4")
                .sizeBytes(512L).width(1920).height(1080).durationMs(10000).coverUrl("cover.jpg").build();
    }
}
