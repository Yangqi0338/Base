package com.newzkl.platform.base.biz.content.domain.video.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoDomainImplDisplaySnapshotTest {

    @Test
    void createGoodsVideoCopiesMaterialDescriptionAndRelationDisplayName() {
        VideoRepository videoRepository = mock(VideoRepository.class);
        MaterialRepository materialRepository = mock(MaterialRepository.class);
        MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
        VideoDomainImpl domain = new VideoDomainImpl(videoRepository, materialRepository, relations,
                mock(MessageApi.class));
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setAccountId(7L);
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        material.setAuditState(AuditEnum.State.SUCCESS);
        material.setUrl("https://cdn/video.mp4");
        material.setDescription("素材描述");
        when(materialRepository.list(any())).thenReturn(List.of(material));
        MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
        expand.setVideoShowSpuName("展示商品名");
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setMaterialId(11L);
        relation.setBizId(9L);
        relation.setExpand(expand);
        when(relations.list(any())).thenReturn(List.of(relation));
        when(videoRepository.save(any())).thenAnswer(invocation -> {
            VideoDTO saved = new VideoDTO();
            saved.setId(51L);
            return saved;
        });

        domain.createGoodsVideo(8L, 11L, 90L, 9L, 7L, null);

        ArgumentCaptor<VideoReq> captor = ArgumentCaptor.forClass(VideoReq.class);
        verify(videoRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("素材描述");
        assertThat(captor.getValue().getSpuName()).isEqualTo("展示商品名");
    }
}
