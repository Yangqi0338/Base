package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.domain.video.impl.VideoDomainImpl;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道视频生命周期回归
 */
class VideoDomainLifecycleTest {

    private final VideoRepository videoRepository = mock(VideoRepository.class);
    private final MaterialRepository materialRepository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final VideoDomain domain = new VideoDomainImpl(videoRepository, materialRepository, relations);

    @Test
    void createsNormalVideoFromApprovedMaterialAndUnbindsOldReference() {
        MaterialDTO material = material(AuditEnum.State.SUCCESS);
        when(materialRepository.list(any())).thenReturn(List.of(material));
        when(relations.list(any())).thenReturn(List.of(
                MaterialRelationDTO.builder().materialId(11L).bizId(9L).build()));
        VideoDTO existing = new VideoDTO();
        existing.setId(50L);
        existing.setMaterialId(12L);
        existing.setGoodsId(90L);
        when(videoRepository.getVideoList(any())).thenReturn(List.of(existing));
        when(videoRepository.save(any())).thenAnswer(invocation -> {
            VideoReq video = invocation.getArgument(0);
            VideoDTO saved = new VideoDTO();
            saved.setId(51L);
            return saved;
        });

        Long videoId = domain.createGoodsVideo(8L, 11L, 90L, 9L, 7L, null);

        assertThat(videoId).isEqualTo(51L);
        verify(videoRepository).updateState(any(), org.mockito.ArgumentMatchers.eq(VideoEnum.State.UNBOUND));
        verify(videoRepository, never()).deleteById(any());
        ArgumentCaptor<VideoReq> created = ArgumentCaptor.forClass(VideoReq.class);
        verify(videoRepository).save(created.capture());
        assertThat(created.getValue().getState()).isEqualTo(VideoEnum.State.NORMAL);
        assertThat(created.getValue().getSupplierId()).isEqualTo(7L);
        assertThat(created.getValue().getSpuId()).isEqualTo(9L);
        assertThat(created.getValue().getIssuerId()).isEqualTo(8L);
    }

    @Test
    void rejectsMaterialThatHasNotPassedAudit() {
        when(materialRepository.list(any())).thenReturn(List.of(material(AuditEnum.State.AUDITING)));

        assertThatThrownBy(() -> domain.createGoodsVideo(8L, 11L, 90L, 9L, 7L, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("素材必须审核通过");
        verify(videoRepository, never()).save(any());
    }

    @Test
    void rejectsMaterialFromAnotherSupplierOrUnrelatedSpu() {
        when(materialRepository.list(any())).thenReturn(List.of(material(AuditEnum.State.SUCCESS)));

        assertThatThrownBy(() -> domain.createGoodsVideo(8L, 11L, 90L, 9L, 6L, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("素材与商品供应商不一致");
        assertThatThrownBy(() -> domain.createGoodsVideo(8L, 11L, 90L, 9L, 7L, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("素材未关联该商品");
        verify(videoRepository, never()).save(any());
    }

    @Test
    void offlineKeepsVideoAndMarksItUnbound() {
        VideoDTO existing = new VideoDTO();
        existing.setId(50L);
        existing.setGoodsId(90L);
        when(videoRepository.detail(any())).thenReturn(existing);

        domain.offlineGoodsVideo(50L);

        verify(videoRepository).updateState(any(), org.mockito.ArgumentMatchers.eq(VideoEnum.State.UNBOUND));
        verify(videoRepository, never()).deleteById(any());
    }

    private MaterialDTO material(AuditEnum.State state) {
        return MaterialDTO.builder().id(11L).accountId(7L).materialNo("M1")
                .bizType(MaterialEnum.BizType.SPU_VIDEO).mediaType(MaterialEnum.MediaType.VIDEO)
                .auditState(state).name("video").url("https://cdn/video.mp4").build();
    }
}
