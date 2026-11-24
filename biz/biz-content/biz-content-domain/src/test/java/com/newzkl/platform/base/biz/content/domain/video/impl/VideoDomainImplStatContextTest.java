package com.newzkl.platform.base.biz.content.domain.video.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VideoDomainImplStatContextTest {

    @Test
    void statContextResolvesBothDimensionsAndServerDuration() {
        VideoRepository videos = mock(VideoRepository.class);
        MaterialRepository materials = mock(MaterialRepository.class);
        VideoDomainImpl domain = new VideoDomainImpl(videos, materials, mock(MaterialRelationRepository.class), mock(MessageApi.class));
        VideoDTO video = new VideoDTO();
        video.setId(100L);
        video.setMaterialId(11L);
        video.setSpuId(9L);
        video.setSupplierId(7L);
        when(videos.detail(any(VideoQuery.class))).thenReturn(video);
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setDurationMs(10000);
        when(materials.detail(any(MaterialQuery.class))).thenReturn(material);

        VideoStatContextDTO result = domain.statContext(100L);

        assertThat(result.getVideoId()).isEqualTo(100L);
        assertThat(result.getMaterialId()).isEqualTo(11L);
        assertThat(result.getSpuId()).isEqualTo(9L);
        assertThat(result.getSupplierId()).isEqualTo(7L);
        assertThat(result.getDurationMs()).isEqualTo(10000);
    }

    @Test
    void statContextReturnsNullForMissingVideo() {
        VideoRepository videos = mock(VideoRepository.class);
        VideoDomainImpl domain = new VideoDomainImpl(videos, mock(MaterialRepository.class),
                mock(MaterialRelationRepository.class), mock(MessageApi.class));

        assertThat(domain.statContext(100L)).isNull();
    }
}
