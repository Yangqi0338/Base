package com.newzkl.platform.base.biz.content.domain.material.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.event.MaterialCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.MaterialRelationCreatedEvent;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectSaveReq.ProjectVideoReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialDomainImplStatisticsEventTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialFileApi fileApi = mock(MaterialFileApi.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final MessageApi messageApi = mock(MessageApi.class);
    private final MaterialDomainImpl domain = new MaterialDomainImpl(repository, fileApi, relations, spuInfoApi,
            mock(VideoRepository.class), messageApi);

    @Test
    void uploadPublishesCreatedMaterialAndAllNewRelations() {
        when(fileApi.verify("https://cdn/video.mp4"))
                .thenReturn(new MaterialFileMeta("video.mp4", 900L, "video/mp4"));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO material = invocation.getArgument(0);
            material.setId(11L);
            return 11L;
        });
        when(spuInfoApi.listByIds(7L, List.of(9L, 10L))).thenReturn(List.of(spu(9L), spu(10L)));
        MaterialUploadItemReq item = new MaterialUploadItemReq();
        item.setUrl("https://cdn/video.mp4");
        item.setName("素材名");
        item.setDurationMs(10000);
        SpuVideoUploadReq req = new SpuVideoUploadReq();
        req.setItem(item);
        req.setSpuIdList(List.of(9L, 10L));

        domain.uploadSpuVideo(7L, req);

        ArgumentCaptor<MaterialCreatedEvent> created = ArgumentCaptor.forClass(MaterialCreatedEvent.class);
        verify(messageApi).publishCreated(created.capture());
        assertThat(created.getValue().getMaterialId()).isEqualTo(11L);
        assertThat(created.getValue().getSupplierId()).isEqualTo(7L);
        assertThat(created.getValue().getOccurredAt()).isNotNull();
        ArgumentCaptor<MaterialRelationCreatedEvent> related = ArgumentCaptor.forClass(MaterialRelationCreatedEvent.class);
        verify(messageApi).publishRelationsCreated(related.capture());
        assertThat(related.getValue().getSupplierId()).isEqualTo(7L);
        assertThat(related.getValue().getOccurredAt()).isNotNull();
        assertThat(related.getValue().getRelations()).hasSize(2);
        assertThat(related.getValue().getRelations())
                .extracting(MaterialRelationCreatedEvent.Item::getMaterialId,
                        MaterialRelationCreatedEvent.Item::getBizId)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(11L, 9L),
                        org.assertj.core.groups.Tuple.tuple(11L, 10L));
    }

    @Test
    void appendPublishesOnlyActuallyAddedRelationDifference() {
        MaterialDTO first = material(11L, MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO second = material(12L, MaterialEnum.BizType.SPU_VIDEO);
        when(repository.list(any())).thenReturn(List.of(first, second));
        when(spuInfoApi.listByIds(7L, List.of(9L))).thenReturn(List.of(spu(9L)));
        MaterialRelationDTO existing = new MaterialRelationDTO();
        existing.setMaterialId(11L);
        existing.setBizId(9L);
        existing.setSort(4);
        when(relations.list(any())).thenReturn(List.of(existing));

        domain.appendSpuVideoRelations(7L, 9L, List.of(11L, 12L, 12L));

        ArgumentCaptor<MaterialRelationCreatedEvent> event = ArgumentCaptor.forClass(MaterialRelationCreatedEvent.class);
        verify(messageApi).publishRelationsCreated(event.capture());
        assertThat(event.getValue().getRelations()).hasSize(1);
        assertThat(event.getValue().getRelations().getFirst().getMaterialId()).isEqualTo(12L);
        assertThat(event.getValue().getRelations().getFirst().getBizId()).isEqualTo(9L);
        verify(messageApi, org.mockito.Mockito.never()).publishCreated(any());
    }

    @Test
    void aiReuseAndRepeatedRelationDoNotPublishCreateFacts() {
        MaterialDTO existing = material(11L, MaterialEnum.BizType.SPU_VIDEO);
        existing.setUrl("https://cdn/video.mp4");
        when(repository.list(any())).thenReturn(List.of(existing));
        when(repository.detail(any(com.newzkl.platform.base.biz.content.model.query.MaterialQuery.class))).thenReturn(existing);
        when(spuInfoApi.listByIds(7L, List.of(9L))).thenReturn(List.of(spu(9L)));
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setMaterialId(11L);
        relation.setBizId(9L);
        when(relations.list(any())).thenReturn(List.of(relation));

        domain.importAiSpuVideo(7L, 9L, "task-1", "https://cdn/video.mp4", 10000);

        verifyNoInteractions(messageApi);
    }

    @Test
    void copiedSpuVideoPublishesOnlyWhenNewMaterialIsInserted() {
        MaterialDTO source = material(11L, null);
        source.setUrl("https://cdn/video.mp4");
        when(repository.detail(any(com.newzkl.platform.base.biz.content.model.query.MaterialQuery.class))).thenReturn(source, (MaterialDTO) null);
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO material = invocation.getArgument(0);
            material.setId(12L);
            return 12L;
        });

        domain.copyOrCreateVideo(7L, MaterialEnum.BizType.SPU_VIDEO, 11L, null);

        ArgumentCaptor<MaterialCreatedEvent> event = ArgumentCaptor.forClass(MaterialCreatedEvent.class);
        verify(messageApi).publishCreated(event.capture());
        assertThat(event.getValue().getMaterialId()).isEqualTo(12L);
        assertThat(event.getValue().getSupplierId()).isEqualTo(7L);
    }

    @Test
    void projectVideoMaterialPublishesCreatedForNonSpuBizType() {
        when(fileApi.verify("https://cdn/project.mp4"))
                .thenReturn(new MaterialFileMeta("project.mp4", 900L, "video/mp4"));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO material = invocation.getArgument(0);
            material.setId(31L);
            return 31L;
        });
        MaterialUploadItemReq item = new MaterialUploadItemReq();
        item.setUrl("https://cdn/project.mp4");
        item.setName("项目视频");
        item.setDurationMs(10000);
        MaterialUploadReq req = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO, List.of(item),
                MaterialEnum.BizType.PROJECT_VIDEO, null);

        domain.upload(7L, req);

        ArgumentCaptor<MaterialCreatedEvent> event = ArgumentCaptor.forClass(MaterialCreatedEvent.class);
        verify(messageApi).publishCreated(event.capture());
        assertThat(event.getValue().getMaterialId()).isEqualTo(31L);
        assertThat(event.getValue().getSupplierId()).isEqualTo(7L);
    }

    @Test
    void ordinaryMaterialWithoutBizTypeDoesNotPublishCreated() {
        when(fileApi.verify("https://cdn/ordinary.mp4"))
                .thenReturn(new MaterialFileMeta("ordinary.mp4", 900L, "video/mp4"));
        MaterialUploadItemReq item = new MaterialUploadItemReq();
        item.setUrl("https://cdn/ordinary.mp4");
        item.setName("普通视频");
        item.setDurationMs(10000);
        MaterialUploadReq req = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO, List.of(item), null, null);

        domain.upload(7L, req);

        verify(messageApi, org.mockito.Mockito.never()).publishCreated(any());
    }

    @Test
    void projectRelationsPublishGenericBusinessRelationEvent() {
        MaterialDTO source = material(11L, MaterialEnum.BizType.PROJECT_VIDEO);
        source.setUrl("https://cdn/project.mp4");
        when(repository.detail(any(com.newzkl.platform.base.biz.content.model.query.MaterialQuery.class)))
                .thenReturn(source);
        ProjectVideoReq item = new ProjectVideoReq();
        item.setId(11L);
        item.setName("项目视频");
        item.setUrl("https://cdn/project.mp4");

        domain.addProjectVideos(7L, 99L, List.of(item));

        ArgumentCaptor<MaterialRelationCreatedEvent> event = ArgumentCaptor.forClass(MaterialRelationCreatedEvent.class);
        verify(messageApi).publishRelationsCreated(event.capture());
        assertThat(event.getValue().getRelations()).hasSize(1);
        assertThat(event.getValue().getRelations().getFirst().getMaterialId()).isEqualTo(11L);
        assertThat(event.getValue().getRelations().getFirst().getBizId()).isEqualTo(99L);
    }

    private SpuSimpleDTO spu(Long id) {
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(id);
        spu.setAccountId(7L);
        return spu;
    }

    private MaterialDTO material(Long id, MaterialEnum.BizType bizType) {
        MaterialDTO material = new MaterialDTO();
        material.setId(id);
        material.setAccountId(7L);
        material.setName("素材" + id);
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(bizType);
        return material;
    }
}
