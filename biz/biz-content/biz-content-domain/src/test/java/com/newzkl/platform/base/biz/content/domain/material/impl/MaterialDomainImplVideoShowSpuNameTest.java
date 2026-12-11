package com.newzkl.platform.base.biz.content.domain.material.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialDomainImplVideoShowSpuNameTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialFileApi fileApi = mock(MaterialFileApi.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final SpuInfoApi spuInfoApi = mock(SpuInfoApi.class);
    private final MessageApi messageApi = mock(MessageApi.class);
    private final MaterialDomainImpl domain = new MaterialDomainImpl(repository, fileApi, relations, spuInfoApi,
            mock(VideoRepository.class), messageApi, mock(FolderApi.class), mock(CacheApi.class));

    @BeforeEach
    void setUp() {
        when(fileApi.verify("https://cdn/video.mp4"))
                .thenReturn(new MaterialFileMeta("video.mp4", 900L, "video/mp4"));
    }

    @Test
    void uploadStoresVideoShowSpuNameInEveryCreatedRelation() {
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO material = invocation.getArgument(0);
            material.setId(11L);
            return 11L;
        });
        SpuSimpleDTO spu = new SpuSimpleDTO();
        spu.setId(9L);
        spu.setAccountId(7L);
        when(spuInfoApi.listByIds(7L, List.of(9L))).thenReturn(List.of(spu));
        MaterialUploadItemReq item = new MaterialUploadItemReq();
        item.setUrl("https://cdn/video.mp4");
        item.setName("素材名");
        item.setDurationMs(10000);
        item.setVideoShowSpuName("渠道展示商品名");
        SpuVideoUploadReq req = new SpuVideoUploadReq();
        req.setItem(item);
        req.setSpuIdList(List.of(9L));

        domain.uploadSpuVideo(7L, req);

        ArgumentCaptor<List<MaterialRelationDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(relations).insertBatch(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        MaterialRelationExpandVO expand = captor.getValue().getFirst().getExpand();
        assertThat(expand.getMaterialName()).isEqualTo("素材名");
        assertThat(expand.getVideoShowSpuName()).isEqualTo("渠道展示商品名");
    }

    @Test
    void editUpdatesVideoShowSpuNameAndPreservesMaterialName() {
        MaterialRelationExpandVO oldExpand = new MaterialRelationExpandVO();
        oldExpand.setMaterialName("关系素材名");
        oldExpand.setVideoShowSpuName("旧展示名");
        prepareEdit(oldExpand, "新展示名");

        domain.edit(7L, editRequest("新展示名"));

        ArgumentCaptor<MaterialRelationDTO> captor = ArgumentCaptor.forClass(MaterialRelationDTO.class);
        verify(relations).update(any(), captor.capture());
        assertThat(captor.getValue().getExpand().getMaterialName()).isEqualTo("关系素材名");
        assertThat(captor.getValue().getExpand().getVideoShowSpuName()).isEqualTo("新展示名");
        verify(messageApi).publishEdit(11L);
    }

    @Test
    void editWithoutVideoShowSpuNamePreservesExistingValue() {
        MaterialRelationExpandVO oldExpand = new MaterialRelationExpandVO();
        oldExpand.setMaterialName("关系素材名");
        oldExpand.setVideoShowSpuName("旧展示名");
        prepareEdit(oldExpand, null);

        domain.edit(7L, editRequest(null));

        verify(relations, org.mockito.Mockito.never()).update(any(), any());
        verify(messageApi, org.mockito.Mockito.never()).publishEdit(any());
    }

    private void prepareEdit(MaterialRelationExpandVO expand, String ignored) {
        MaterialDTO material = new MaterialDTO();
        material.setId(11L);
        material.setAccountId(7L);
        material.setMaterialNo("M-11");
        material.setMediaType(MaterialEnum.MediaType.VIDEO);
        material.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        material.setUrl("https://cdn/video.mp4");
        material.setName("素材名");
        material.setDurationMs(10000);
        when(repository.detail(any(MaterialQuery.class))).thenReturn(material);
        when(repository.updateContent(any())).thenReturn(1);
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setMaterialId(11L);
        relation.setBizId(9L);
        relation.setType(MaterialEnum.BizType.SPU_VIDEO);
        relation.setExpand(expand);
        when(relations.list(any())).thenReturn(List.of(relation));
    }

    private MaterialEditReq editRequest(String videoShowSpuName) {
        MaterialEditReq req = new MaterialEditReq();
        req.setMaterialNo("M-11");
        req.setUrl("https://cdn/video.mp4");
        req.setDurationMs(10000);
        req.setVideoShowSpuName(videoShowSpuName);
        return req;
    }
}
