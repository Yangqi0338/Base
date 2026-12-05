package com.newzkl.platform.base.biz.content.domain.material.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialSpuStatQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialSpuStatRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 素材文件夹、商品引用统计与列表首个商品
 */
class MaterialDomainImplFolderTest {

    private static final Long ACCOUNT_ID = 7L;

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final FolderApi folderApi = mock(FolderApi.class);
    private final MaterialDomainImpl domain = new MaterialDomainImpl(repository, mock(MaterialFileApi.class), relations,
            spuInfoApi, mock(VideoRepository.class), mock(MessageApi.class), folderApi, mock(CacheApi.class));

    @Test
    void capacityCountsOrdinaryMaterialsAgainstMaxCount() {
        when(repository.count(any())).thenReturn(120);

        assertThat(domain.capacity(ACCOUNT_ID).getUsed()).isEqualTo(120);
        assertThat(domain.capacity(ACCOUNT_ID).getMax()).isEqualTo(MaterialProperties.maxCount);
    }

    @Test
    void spuStatOrdersByCountThenIdAndLimitsTopN() {
        when(repository.list(any())).thenReturn(List.of(material(1L, null), material(2L, null), material(3L, null)));
        when(relations.list(any())).thenReturn(List.of(
                relation(1L, 30L), relation(2L, 30L), relation(3L, 30L),
                relation(1L, 10L), relation(2L, 10L),
                relation(1L, 20L), relation(2L, 20L),
                relation(3L, 40L)));
        when(spuInfoApi.listByIds(eq(ACCOUNT_ID), anyList())).thenReturn(List.of(spu(30L), spu(10L)));
        MaterialSpuStatQuery query = new MaterialSpuStatQuery();
        query.setTopN(3);

        MaterialSpuStatRes result = domain.spuStat(ACCOUNT_ID, query);

        assertThat(result.getSpuIdList()).containsExactly(30L, 10L, 20L, 40L);
        assertThat(result.getTopList()).extracting(item -> item.getSpu().getId()).containsExactly(30L, 10L, 20L);
        assertThat(result.getTopList()).extracting(MaterialSpuStatRes.Item::getCount).containsExactly(3, 2, 2);
        assertThat(result.getTopList().get(0).getSpu().getName()).isEqualTo("商品30");
        // 商品已删除时只回填主键
        assertThat(result.getTopList().get(2).getSpu().getName()).isNull();
    }

    @Test
    void spuStatWithoutMaterialsReturnsEmpty() {
        when(repository.list(any())).thenReturn(List.of());

        MaterialSpuStatRes result = domain.spuStat(ACCOUNT_ID, new MaterialSpuStatQuery());

        assertThat(result.getTopList()).isEmpty();
        assertThat(result.getSpuIdList()).isEmpty();
        verify(relations, never()).list(any());
    }

    @Test
    void pageFilterBySpuReturnsEmptyWhenNoRelation() {
        when(relations.list(any())).thenReturn(List.of());
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(ACCOUNT_ID);
        query.setSpuIdList(List.of(30L));

        Page<MaterialRes> page = domain.page(query);

        assertThat(page.getRecords()).isEmpty();
        assertThat(page.getTotal()).isZero();
        verify(repository, never()).page(any());
    }

    @Test
    void pageFiltersBySpuAndFillsFirstSpu() {
        when(relations.list(any())).thenReturn(List.of(relation(1L, 30L, 2, 102L), relation(1L, 20L, 1, 101L)));
        when(repository.page(any())).thenReturn(new Page<MaterialDTO>(1, 10, 1).setRecords(List.of(material(1L, null))));
        when(spuInfoApi.listByIds(eq(ACCOUNT_ID), anyList())).thenReturn(List.of(spu(20L)));
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(ACCOUNT_ID);
        query.setSpuIdList(List.of(30L, 20L));

        Page<MaterialRes> page = domain.page(query);

        assertThat(query.getIdList()).containsExactly(1L);
        assertThat(page.getRecords().getFirst().getFirstSpu().getId()).isEqualTo(20L);
    }

    @Test
    void appendSpuVideoRelationsAddsSpuMaterialRelationForOriginalMaterial() {
        MaterialDTO copy = material(11L, MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO original = material(1L, null);
        when(repository.list(any())).thenAnswer(invocation -> {
            MaterialQuery query = invocation.getArgument(0);
            return query.getUrls() == null ? List.of(copy) : List.of(original);
        });
        SpuSimpleDTO spu = spu(9L);
        spu.setAccountId(ACCOUNT_ID);
        when(spuInfoApi.listByIds(ACCOUNT_ID, List.of(9L))).thenReturn(List.of(spu));
        when(relations.list(any())).thenReturn(List.of());

        domain.appendSpuVideoRelations(ACCOUNT_ID, 9L, List.of(11L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MaterialRelationDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(relations, org.mockito.Mockito.times(2)).insertBatch(captor.capture());
        MaterialRelationDTO reference = captor.getAllValues().get(1).getFirst();
        assertThat(reference.getMaterialId()).isEqualTo(1L);
        assertThat(reference.getBizId()).isEqualTo(9L);
        assertThat(reference.getType()).isEqualTo(MaterialEnum.BizType.SPU_MATERIAL);
    }

    @Test
    void deleteOrdinaryCascadesReferenceAndDecrementsFolders() {
        MaterialDTO first = material(1L, null);
        first.setFolderId(100L);
        MaterialDTO second = material(2L, null);
        second.setFolderId(100L);
        when(repository.list(any())).thenReturn(List.of(first, second));

        domain.delete(ACCOUNT_ID, List.of("M-1", "M-2"));

        ArgumentCaptor<MaterialRelationQuery> relationQuery = ArgumentCaptor.forClass(MaterialRelationQuery.class);
        verify(relations).delete(relationQuery.capture());
        assertThat(relationQuery.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_MATERIAL);
        verify(folderApi).publishCount(ACCOUNT_ID, Map.of(100L, -2));
    }

    @Test
    void moveUsesAffectedRowsForDeltas() {
        MaterialDTO first = material(1L, null);
        first.setFolderId(100L);
        MaterialDTO second = material(2L, null);
        second.setFolderId(200L);
        when(repository.list(any())).thenReturn(List.of(first, second));
        when(folderApi.resolve(ACCOUNT_ID, 200L)).thenReturn(200L);
        when(repository.moveFolder(ACCOUNT_ID, List.of(1L), 100L, 200L)).thenReturn(1);

        domain.move(ACCOUNT_ID, List.of("M-1", "M-2"), 200L);

        verify(folderApi).publishCount(ACCOUNT_ID, Map.of(100L, -1, 200L, 1));
    }

    @Test
    void moveRejectsBusinessMaterial() {
        when(repository.list(any())).thenReturn(List.of(material(11L, MaterialEnum.BizType.SPU_VIDEO)));

        assertThatThrownBy(() -> domain.move(ACCOUNT_ID, List.of("M-11"), 200L))
                .isInstanceOf(BusinessException.class);
        verify(folderApi, never()).resolve(any(), any());
    }

    private MaterialDTO material(Long id, MaterialEnum.BizType bizType) {
        MaterialDTO material = new MaterialDTO();
        material.setId(id);
        material.setAccountId(ACCOUNT_ID);
        material.setMaterialNo("M-" + id);
        material.setName("素材" + id);
        material.setUrl("https://cdn/" + (bizType == null ? id : 1L) + ".mp4");
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(bizType);
        return material;
    }

    private MaterialRelationDTO relation(Long materialId, Long spuId) {
        return relation(materialId, spuId, null, null);
    }

    private MaterialRelationDTO relation(Long materialId, Long spuId, Integer sort, Long id) {
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setId(id);
        relation.setMaterialId(materialId);
        relation.setBizId(spuId);
        relation.setSort(sort);
        relation.setType(MaterialEnum.BizType.SPU_MATERIAL);
        return relation;
    }

    private SpuSimpleDTO spu(Long id) {
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(id);
        spu.setName("商品" + id);
        return spu;
    }
}
