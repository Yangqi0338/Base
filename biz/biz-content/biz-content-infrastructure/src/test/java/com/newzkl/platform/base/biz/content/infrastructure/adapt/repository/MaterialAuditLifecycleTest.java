package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 视频素材审核与描述回归
 */
class MaterialAuditLifecycleTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialFileApi fileApi = mock(MaterialFileApi.class);
    private final MaterialDomain domain = new MaterialDomainImpl(repository, fileApi,
            mock(MaterialRelationRepository.class), mock(SpuInfoApi.class),
            mock(VideoRepository.class), mock(MessageApi.class), mock(FolderApi.class));

    @Test
    void standaloneUploadStartsAwaitingAuditAndReturnsDescription() throws Exception {
        SpuVideoUploadReq req = objectMapper.readValue("""
                {"item":{"url":"https://cdn/video.mp4","name":"video","durationMs":10000,
                "description":"新品介绍"},"spuIdList":[]}
                """, SpuVideoUploadReq.class);
        when(fileApi.verify("https://cdn/video.mp4"))
                .thenReturn(new MaterialFileMeta("video.mp4", 512L, "video/mp4"));
        when(repository.save(any())).thenAnswer(invocation -> {
            MaterialDTO saved = invocation.getArgument(0);
            saved.setId(11L);
            return 11L;
        });

        MaterialUploadRes result = domain.uploadSpuVideo(7L, req);

        assertThat(result.getMaterials()).hasSize(1);
        JsonNode material = objectMapper.valueToTree(result.getMaterials().getFirst());
        assertThat(material.path("description").asText()).isEqualTo("新品介绍");
        assertThat(material.path("auditState").isInt()).isTrue();
        assertThat(material.path("auditState").asInt()).isEqualTo(1);
        ArgumentCaptor<MaterialDTO> saved = ArgumentCaptor.forClass(MaterialDTO.class);
        org.mockito.Mockito.verify(repository).save(saved.capture());
        assertThat(objectMapper.valueToTree(saved.getValue()).path("auditState").asInt(-1)).isEqualTo(1);
    }

    @Test
    void replacingApprovedVideoRequiresReviewAgain() throws Exception {
        MaterialDTO stored = objectMapper.readValue("""
                {"id":11,"accountId":7,"materialNo":"M1","bizType":1,"mediaType":1,"source":0,
                "name":"video","url":"https://cdn/old.mp4","format":"mp4","sizeBytes":512,
                "durationMs":10000,"auditState":2,"auditTime":[2026,11,16,10,0],
                "lastRefuseReason":"old"}
                """, MaterialDTO.class);
        MaterialEditReq req = objectMapper.readValue("""
                {"materialNo":"M1","url":"https://cdn/new.mp4","durationMs":12000,"description":"new description"}
                """, MaterialEditReq.class);
        when(repository.detail(any())).thenReturn(stored);
        when(repository.list(argThat(query -> query != null && query.getUrls() != null))).thenReturn(List.of());
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 1024L, "video/mp4"));
        when(repository.list(argThat(query -> query != null && query.getUrls() == null))).thenReturn(List.of(stored));
        when(repository.updateContent(stored)).thenReturn(1);

        domain.edit(7L, req);

        JsonNode edited = objectMapper.valueToTree(stored);
        assertThat(edited.path("description").asText()).isEqualTo("new description");
        assertThat(edited.path("auditState").asInt(-1)).isEqualTo(1);
        assertThat(edited.get("auditTime").isNull()).isTrue();
        assertThat(edited.get("lastRefuseReason").isNull()).isTrue();
    }
}
