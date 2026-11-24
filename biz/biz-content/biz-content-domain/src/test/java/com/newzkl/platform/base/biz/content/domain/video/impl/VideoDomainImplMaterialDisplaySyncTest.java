package com.newzkl.platform.base.biz.content.domain.video.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoDomainImplMaterialDisplaySyncTest {

    private final VideoRepository videoRepository = mock(VideoRepository.class);
    private final MaterialRepository materialRepository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final VideoDomainImpl domain = new VideoDomainImpl(videoRepository, materialRepository, relations,
            mock(MessageApi.class));

    @Test
    void syncUpdatesOnlyChangedNormalVideosWithLatestMaterialAndRelationDisplay() {
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        material.setName("新素材名");
        material.setDescription("新描述");
        when(materialRepository.detail(any(MaterialQuery.class))).thenReturn(material);
        MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
        expand.setVideoShowSpuName("新展示商品名");
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setMaterialId(11L);
        relation.setBizId(9L);
        relation.setExpand(expand);
        when(relations.list(any())).thenReturn(List.of(relation));
        VideoDTO changed = video(51L, "旧素材名", "旧描述", "旧展示商品名");
        VideoDTO unchanged = video(52L, "新素材名", "新描述", "新展示商品名");
        when(videoRepository.getVideoList(any())).thenReturn(List.of(changed, unchanged));

        domain.syncMaterialDisplay(11L);

        ArgumentCaptor<VideoReq> captor = ArgumentCaptor.forClass(VideoReq.class);
        verify(videoRepository).update(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(51L);
        assertThat(captor.getValue().getName()).isEqualTo("新素材名");
        assertThat(captor.getValue().getDescription()).isEqualTo("新描述");
        assertThat(captor.getValue().getSpuName()).isEqualTo("新展示商品名");
        verify(videoRepository).getVideoList(org.mockito.ArgumentMatchers.argThat(
                query -> query.getMaterialId().equals(11L) && query.getState() == VideoEnum.State.NORMAL));
    }

    @Test
    void syncIgnoresNonSpuVideoMaterial() {
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(MaterialEnum.BizType.PROJECT_VIDEO);
        when(materialRepository.detail(any(MaterialQuery.class))).thenReturn(material);

        domain.syncMaterialDisplay(11L);

        verify(videoRepository, never()).update(any());
        verify(videoRepository, never()).getVideoList(any());
    }

    private VideoDTO video(Long id, String name, String description, String spuName) {
        VideoDTO video = new VideoDTO();
        video.setId(id);
        video.setMaterialId(11L);
        video.setSpuId(9L);
        video.setState(VideoEnum.State.NORMAL);
        video.setName(name);
        video.setDescription(description);
        video.setSpuName(spuName);
        return video;
    }
}
