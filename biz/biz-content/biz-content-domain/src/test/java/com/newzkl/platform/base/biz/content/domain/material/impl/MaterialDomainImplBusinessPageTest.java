package com.newzkl.platform.base.biz.content.domain.material.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MaterialDomainImplBusinessPageTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final MaterialDomainImpl domain = new MaterialDomainImpl(repository, mock(MaterialFileApi.class), relations,
            spuInfoApi, mock(VideoRepository.class), mock(MessageApi.class), mock(FolderApi.class),
            mock(CacheApi.class));

    @Test
    void businessPageReturnsAllSpuByRelationOrderAndKeepsFirstAsLegacySpu() {
        MaterialDTO material = material();
        when(repository.page(any())).thenReturn(new Page<MaterialDTO>(1, 10, 1).setRecords(List.of(material)));
        when(relations.list(any())).thenReturn(List.of(relation(21L, 2, 21L), relation(20L, 1, 20L)));
        when(spuInfoApi.listByIds(any(), any())).thenReturn(List.of(spu(21L), spu(20L)));
        MaterialQuery query = new MaterialQuery();
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setPageNo(1);
        query.setPageSize(10);

        MaterialBizRes result = domain.businessPage(7L, query).getRecords().getFirst();

        assertThat(result.getSpuList()).extracting(item -> item.getId()).containsExactly(20L, 21L);
        assertThat(result.getSpuList()).extracting(item -> item.getName()).containsExactly("商品20", "商品21");
        assertThat(result.getSpuList()).extracting(item -> item.getImg()).containsExactly("20.jpg", "21.jpg");
        assertThat(result.getSpu().getId()).isEqualTo(20L);
        assertThat(result.getExpandVO().getVideoShowSpuName()).isEqualTo("展示20");
    }

    @Test
    void detailReturnsFirstRelationExpandForBusinessMaterial() {
        MaterialDTO material = material();
        when(repository.detail(any(MaterialQuery.class))).thenReturn(material);
        when(relations.list(any())).thenReturn(List.of(relation(20L, 1, 20L)));

        MaterialRes result = domain.detail(new MaterialQuery());

        assertThat(result.getExpandVO().getMaterialName()).isEqualTo("关系素材20");
        assertThat(result.getExpandVO().getVideoShowSpuName()).isEqualTo("展示20");
        assertThat(result.getBusinessKey()).containsExactly("20");
    }

    private MaterialDTO material() {
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setMaterialNo("M-11");
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        return material;
    }

    private MaterialRelationDTO relation(Long id, int sort, Long spuId) {
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setId(id);
        relation.setMaterialId(11L);
        relation.setBizId(spuId);
        relation.setSort(sort);
        relation.setType(MaterialEnum.BizType.SPU_VIDEO);
        MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
        expand.setMaterialName("关系素材" + spuId);
        expand.setVideoShowSpuName("展示" + spuId);
        relation.setExpand(expand);
        return relation;
    }

    private SpuSimpleDTO spu(Long id) {
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(id);
        spu.setName("商品" + id);
        spu.setImg(id + ".jpg");
        return spu;
    }
}
