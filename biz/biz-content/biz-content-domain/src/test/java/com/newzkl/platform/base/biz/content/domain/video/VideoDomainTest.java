package com.newzkl.platform.base.biz.content.domain.video;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoDomainTest {

    @Mock
    private VideoRepository videoRepository;
    @Mock
    private MaterialRepository materialRepository;

    @InjectMocks
    private VideoDomain videoDomain;

    @Test
    void offlineGoodsVideoIgnoresMissingVideo() {
//        when(videoRepository.getById(40L)).thenReturn(null);

        assertThatNoException().isThrownBy(() -> videoDomain.offlineGoodsVideo(40L));

        verify(videoRepository, never()).deleteById(40L);
    }
}
