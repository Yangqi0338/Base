package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.domain.material.impl.MaterialDomainImpl;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 素材解绑与删除守卫回归
 */
class MaterialDomainUnbindTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final VideoRepository videoRepository = mock(VideoRepository.class);
    private final MaterialDomain domain = new MaterialDomainImpl(repository, mock(MaterialFileApi.class), relations,
            mock(SpuInfoApi.class), videoRepository, mock(MessageApi.class), mock(FolderApi.class));

    @Test
    void unbindDeletesOnlyRequestedRelationsAndUnbindsChannelVideos() {
        when(repository.detail(any())).thenReturn(material());
        when(relations.list(any())).thenReturn(List.of(relation(9L), relation(10L)));
        domain.unbindSpuVideos(7L, "M1", List.of(9L, 10L, 9L));

        verify(relations).delete(any());
        verify(videoRepository).updateState(org.mockito.ArgumentMatchers.argThat(
                query -> query != null && Long.valueOf(9L).equals(query.getSpuId())), org.mockito.ArgumentMatchers.eq(VideoEnum.State.UNBOUND));
        verify(videoRepository).updateState(org.mockito.ArgumentMatchers.argThat(
                query -> query != null && Long.valueOf(10L).equals(query.getSpuId())), org.mockito.ArgumentMatchers.eq(VideoEnum.State.UNBOUND));
    }

    @Test
    void repeatedUnbindHasNoSideEffects() {
        when(repository.detail(any())).thenReturn(material());
        when(relations.list(any())).thenReturn(List.of());

        domain.unbindSpuVideos(7L, "M1", List.of(9L));

        verify(relations, never()).delete(any());
        verify(videoRepository, never()).updateState(any(), any());
    }

    @Test
    void deleteRejectsMaterialWithNormalChannelVideo() {
        when(repository.list(any())).thenReturn(List.of(material()));
        when(relations.count(any())).thenReturn(0);
        when(videoRepository.count(any())).thenReturn(1);

        assertThatThrownBy(() -> domain.delete(7L, List.of("M1")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("请先解除绑定");
        verify(repository, never()).delete(any());
    }

    private MaterialDTO material() {
        return MaterialDTO.builder().id(11L).accountId(7L).materialNo("M1")
                .bizType(MaterialEnum.BizType.SPU_VIDEO).mediaType(MaterialEnum.MediaType.VIDEO).build();
    }

    private MaterialRelationDTO relation(Long spuId) {
        return MaterialRelationDTO.builder().materialId(11L).bizId(spuId)
                .type(MaterialEnum.BizType.SPU_VIDEO).build();
    }

}
