package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SPU 视频追加绑定领域测试
 */
class SpuDomainImplVideoBindingTest {

    private final SpuRepository spuRepository = mock(SpuRepository.class);
    private final MaterialVideoApi materialVideoApi = mock(MaterialVideoApi.class);
    private SpuDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SpuDomainImpl(spuRepository, mock(SpuCategoryRepository.class), mock(BrandRepository.class),
                mock(EventApi.class), mock(DistributionApi.class), mock(AccountBriefApi.class), materialVideoApi,
                mock(DictApi.class), null, SpuDomainImplTestSupport.spuAssembler());
        SpuDTO spu = new SpuDTO();
        spu.setId(9L);
        spu.setAccountId(7L);
        spu.setVideo(new ArrayList<>(List.of("https://cdn/a.mp4", "https://cdn/b.mp4")));
        when(spuRepository.detail(9L)).thenReturn(spu);
    }

    @Test
    void appendsNewUrlsAndRelationsWhilePreservingExistingData() {
        MaterialInfo first = material(1L, "first");
        MaterialInfo second = material(2L, "second");
        MaterialInfo duplicate = material(3L, "duplicate");
        when(materialVideoApi.prepareSpuVideo(7L, first)).thenReturn(video(22L, "https://cdn/c.mp4"));
        when(materialVideoApi.prepareSpuVideo(7L, second)).thenReturn(video(11L, "https://cdn/a.mp4"));
        when(materialVideoApi.prepareSpuVideo(7L, duplicate)).thenReturn(video(22L, "https://cdn/c.mp4"));

        domain.appendSpuVideos(7L, 9L, List.of(first, second, duplicate));

        ArgumentCaptor<SpuDTO> patch = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuUpdate(patch.capture());
        assertThat(patch.getValue().getId()).isEqualTo(9L);
        assertThat(patch.getValue().getVideo())
                .containsExactly("https://cdn/a.mp4", "https://cdn/b.mp4", "https://cdn/c.mp4");
        verify(materialVideoApi).appendSpuVideoRelations(7L, 9L, List.of(22L, 11L));
    }

    @Test
    void emptyListDoesNotPrepareOrWrite() {
        domain.appendSpuVideos(7L, 9L, List.of());

        verify(spuRepository, never()).spuUpdate(any());
        verify(materialVideoApi, never()).prepareSpuVideo(any(), any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    @Test
    void foreignSpuDoesNotPrepareOrWrite() {
        when(spuRepository.detail(9L)).thenReturn(null);

        assertThatThrownBy(() -> domain.appendSpuVideos(7L, 9L, List.of(material(1L, "first"))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("商品不存在或不属于当前账号");
        verify(materialVideoApi, never()).prepareSpuVideo(any(), any());
        verify(spuRepository, never()).spuUpdate(any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    @Test
    void materialFailureKeepsSnapshotAndOldRelations() {
        MaterialInfo invalid = material(1L, "invalid");
        when(materialVideoApi.prepareSpuVideo(7L, invalid))
                .thenThrow(new BusinessException(com.newzkl.platform.base.common.core.model.exception.BaseErrorCode.NODATA,
                        "素材不存在"));

        assertThatThrownBy(() -> domain.appendSpuVideos(7L, 9L, List.of(invalid)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("素材不存在");
        verify(spuRepository, never()).spuUpdate(any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    @Test
    void conflictingUrlsForSameResolvedMaterialAreRejectedBeforeWrite() {
        MaterialInfo first = material(1L, "first");
        MaterialInfo duplicate = material(2L, "duplicate");
        when(materialVideoApi.prepareSpuVideo(7L, first)).thenReturn(video(22L, "https://cdn/one.mp4"));
        when(materialVideoApi.prepareSpuVideo(7L, duplicate)).thenReturn(video(22L, "https://cdn/two.mp4"));

        assertThatThrownBy(() -> domain.appendSpuVideos(7L, 9L, List.of(first, duplicate)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("同一视频素材不能指定不同地址");
        verify(spuRepository, never()).spuUpdate(any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    private static MaterialInfo material(Long id, String url) {
        MaterialInfo material = new MaterialInfo();
        material.setId(id);
        material.setUrl(url);
        return material;
    }

    private static MaterialVideoDTO video(Long id, String url) {
        MaterialVideoDTO video = new MaterialVideoDTO();
        video.setId(id);
        video.setUrl(url);
        return video;
    }
}
