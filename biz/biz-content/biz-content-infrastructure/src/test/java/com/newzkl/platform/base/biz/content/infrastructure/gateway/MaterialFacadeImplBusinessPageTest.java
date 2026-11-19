package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessItemRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessPageRpcQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.SpuSimpleVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialFacadeImplBusinessPageTest {

    @Test
    void businessPageKeepsSourceFieldsAndForcesCurrentSupplier() {
        MaterialDomain materialDomain = mock(MaterialDomain.class);
        MaterialFacadeImpl facade = new MaterialFacadeImpl(mock(MaterialRelationRepository.class),
                mock(MaterialRepository.class), materialDomain, mock(MaterialFileApi.class));
        MaterialBizRes source = new MaterialBizRes();
        source.setId(11L);
        source.setMaterialNo("M-11");
        source.setDescription("素材描述");
        source.setAuditState(AuditEnum.State.SUCCESS);
        source.setMediaType(MaterialEnum.MediaType.VIDEO);
        source.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        SpuSimpleVO spu = new SpuSimpleVO();
        spu.setId(21L);
        spu.setCode("SPU-21");
        spu.setName("商品名称");
        spu.setImg("cover.jpg");
        source.setSpu(spu);
        when(materialDomain.businessPage(eq(7L), anyQuery())).thenReturn(new Page<MaterialBizRes>(2, 5, 18)
                .setRecords(List.of(source)));
        MaterialBusinessPageRpcQuery query = new MaterialBusinessPageRpcQuery();
        query.setAccountId(99L);
        query.setPageNo(2);
        query.setPageSize(5);
        query.setMediaType(MaterialEnum.MediaType.VIDEO);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);

        Page<MaterialBusinessItemRpcVO> result = facade.businessPage(query);

        assertThat(result.getCurrent()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getTotal()).isEqualTo(18);
        assertThat(result.getRecords()).hasSize(1);
        MaterialBusinessItemRpcVO item = result.getRecords().getFirst();
        assertThat(item.getId()).isEqualTo(11L);
        assertThat(item.getMaterialNo()).isEqualTo("M-11");
        assertThat(item.getDescription()).isEqualTo("素材描述");
        assertThat(item.getAuditState()).isEqualTo(AuditEnum.State.SUCCESS);
        assertThat(item.getSpu().getId()).isEqualTo(21L);
        assertThat(item.getSpu().getCode()).isEqualTo("SPU-21");
        ArgumentCaptor<MaterialQuery> captured = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(materialDomain).businessPage(eq(7L), captured.capture());
        assertThat(captured.getValue().getAccountId()).isEqualTo(7L);
        assertThat(captured.getValue().getPageNo()).isEqualTo(2);
        assertThat(captured.getValue().getPageSize()).isEqualTo(5);
    }

    private MaterialQuery anyQuery() {
        return org.mockito.ArgumentMatchers.any(MaterialQuery.class);
    }
}
