package com.newzkl.platform.base.biz.content.domain.material.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoCountRpcVO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * SPU 视频绑定数量统计测试
 */
class MaterialSpuVideoCountTest {

    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final MaterialDomainImpl domain = new MaterialDomainImpl(mock(MaterialRepository.class),
            mock(MaterialFileApi.class), relations, mock(SpuInfoApi.class), mock(VideoRepository.class),
            mock(MessageApi.class), mock(FolderApi.class), mock(CacheApi.class));

    @Test
    void countsDistinctMaterialsForEachSpu() {
        when(relations.list(any())).thenReturn(List.of(
                relation(1L, 11L), relation(1L, 11L), relation(1L, 22L), relation(1L, null),
                relation(2L, 33L)));

        List<MaterialSpuVideoCountRpcVO> result = domain.spuVideoCounts(List.of(1L, 2L));

        Map<Long, Integer> counts = new HashMap<>();
        for (MaterialSpuVideoCountRpcVO item : result) {
            counts.put(item.getSpuId(), item.getVideoCount());
        }
        assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(1L, 2, 2L, 1));
    }

    @Test
    void emptySpuIdsReturnEmptyWithoutQueryingRelations() {
        List<MaterialSpuVideoCountRpcVO> result = domain.spuVideoCounts(List.of());

        assertThat(result).isEmpty();
        verifyNoInteractions(relations);
    }

    private static MaterialRelationDTO relation(Long spuId, Long materialId) {
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setBizId(spuId);
        relation.setMaterialId(materialId);
        return relation;
    }
}
