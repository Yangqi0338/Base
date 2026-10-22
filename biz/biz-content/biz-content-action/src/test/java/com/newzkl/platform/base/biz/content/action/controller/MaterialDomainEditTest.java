package com.newzkl.platform.base.biz.content.action.controller;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.domain.material.MaterialRelationDomain;
import com.newzkl.platform.base.biz.content.model.material.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.material.MaterialLimits;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialSource;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 素材详情与编辑规则回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class MaterialDomainEditTest {

    /**
     * 素材仓储
     */
    @Mock
    private MaterialRepository repository;

    /**
     * 文件校验端口
     */
    @Mock
    private MaterialFileApi fileApi;

    /**
     * 素材关系服务
     */
    @Mock
    private MaterialRelationDomain relationDomain;

    /**
     * 被测素材服务
     */
    @InjectMocks
    private MaterialDomain domain;

    @Test
    void detailUsesAccountAndReturnsNativeFields() {
        MaterialDTO stored = storedVideo();
        when(repository.findByNo(7L, "M1")).thenReturn(stored);

        MaterialRes result = domain.detail(7L, "M1");

        assertThat(result.getId()).isEqualTo(81L);
        assertThat(result.getMaterialNo()).isEqualTo("M1");
        assertThat(result.getUrl()).isEqualTo(stored.getUrl());
        assertThat(result.getCoverUrl()).isEqualTo("cover.jpg");
        assertThat(result.getDurationMs()).isEqualTo(10000);
        assertThat(result.getUploadTime()).isEqualTo(stored.getCreateTime());
        verify(repository).findByNo(7L, "M1");
    }

    @Test
    void detailDoesNotFallBackToAnotherAccount() {
        assertThatThrownBy(() -> domain.detail(8L, "M1"))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
        verify(repository).findByNo(8L, "M1");
        verifyNoInteractions(fileApi, relationDomain);
    }

    @Test
    void editRejectsMissingOrForeignMaterialBeforeFileAccess() {
        assertThatThrownBy(() -> domain.edit(8L, editRequest(), limits()))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
        verify(repository, never()).updateContent(any());
        verifyNoInteractions(fileApi, relationDomain);
    }

    @Test
    void sameUrlPreservesOmittedFieldsAndMaterialIdentity() {
        MaterialDTO stored = prepareVideo();
        when(repository.listDisplayNames(7L)).thenReturn(List.of("original"));
        when(repository.updateContent(any())).thenReturn(1);

        domain.edit(7L, editRequest(), limits());

        assertThat(stored.getId()).isEqualTo(81L);
        assertThat(stored.getAccountId()).isEqualTo(7L);
        assertThat(stored.getMaterialNo()).isEqualTo("M1");
        assertThat(stored.getSource()).isEqualTo(MaterialSource.LOCAL);
        assertThat(stored.getMediaType()).isEqualTo(MaterialMediaType.VIDEO);
        assertThat(stored.getSourceBizNo()).isEqualTo("origin");
        assertThat(stored.getName()).isEqualTo("original");
        assertThat(stored.getWidth()).isEqualTo(1920);
        assertThat(stored.getDurationMs()).isEqualTo(10000);
        assertThat(stored.getCoverUrl()).isEqualTo("cover.jpg");
        assertThat(stored.getSizeBytes()).isEqualTo(512L);
        verify(repository).updateContent(stored);
        verifyNoInteractions(relationDomain);
    }

    @Test
    void replacingVideoRequiresNewDuration() {
        MaterialDTO stored = storedVideo();
        when(repository.findByNo(7L, "M1")).thenReturn(stored);
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 512L, "video/mp4"));
        MaterialEditReq req = editRequest();
        req.setUrl("https://cdn/new.mp4");

        assertThatThrownBy(() -> domain.edit(7L, req, limits()))
                .isInstanceOf(BusinessException.class).hasMessage("视频时长缺失，无法校验");
        verify(repository, never()).updateContent(any());
        assertThat(stored.getUrl()).isEqualTo("https://cdn/old.mp4");
    }

    @Test
    void replacingVideoResetsOldDimensionsAndCover() {
        MaterialDTO stored = storedVideo();
        when(repository.findByNo(7L, "M1")).thenReturn(stored);
        when(fileApi.verify("https://cdn/new.mp4"))
                .thenReturn(new MaterialFileMeta("new.mp4", 900L, "video/mp4"));
        when(repository.listDisplayNames(7L)).thenReturn(List.of("original"));
        when(repository.updateContent(any())).thenReturn(1);
        MaterialEditReq req = editRequest();
        req.setUrl("https://cdn/new.mp4");
        req.setDurationMs(20000);

        domain.edit(7L, req, limits());

        assertThat(stored.getUrl()).isEqualTo("https://cdn/new.mp4");
        assertThat(stored.getDurationMs()).isEqualTo(20000);
        assertThat(stored.getWidth()).isNull();
        assertThat(stored.getHeight()).isNull();
        assertThat(stored.getCoverUrl()).isNull();
        assertThat(stored.getName()).isEqualTo("original");
        assertThat(stored.getSizeBytes()).isEqualTo(900L);
        verify(repository).updateContent(stored);
    }

    @Test
    void duplicateUrlFailsBeforeRemoteRead() {
        when(repository.findByNo(7L, "M1")).thenReturn(storedVideo());
        when(repository.existsUrls(7L, List.of("https://cdn/new.mp4")))
                .thenReturn(List.of("https://cdn/new.mp4"));
        MaterialEditReq req = editRequest();
        req.setUrl("https://cdn/new.mp4");

        assertThatThrownBy(() -> domain.edit(7L, req, limits()))
                .isInstanceOf(BusinessException.class).hasMessage("素材已存在");
        verifyNoInteractions(fileApi);
        verify(repository, never()).updateContent(any());
    }

    @Test
    void invalidRemoteFileNeverWrites() {
        when(repository.findByNo(7L, "M1")).thenReturn(storedVideo());
        when(fileApi.verify("https://cdn/old.mp4"))
                .thenThrow(new BusinessException(BaseErrorCode.PARAM, "文件不存在"));

        assertThatThrownBy(() -> domain.edit(7L, editRequest(), limits()))
                .isInstanceOf(BusinessException.class).hasMessage("文件不存在");
        verify(repository, never()).updateContent(any());
    }

    @Test
    void durationLimitStillAppliesDuringEdit() {
        prepareVideo();
        MaterialEditReq req = editRequest();
        req.setDurationMs(61000);

        assertThatThrownBy(() -> domain.edit(7L, req, limits()))
                .isInstanceOf(BusinessException.class).hasMessage("视频时长不能超过 60 秒");
        verify(repository, never()).updateContent(any());
    }

    @Test
    void serverReportedVideoSizeCannotBeOverriddenByClient() {
        when(repository.findByNo(7L, "M1")).thenReturn(storedVideo());
        when(fileApi.verify("https://cdn/old.mp4"))
                .thenReturn(new MaterialFileMeta("old.mp4", 4096L, "mp4"));
        MaterialEditReq req = editRequest();
        req.setSizeBytes(1L);

        assertThatThrownBy(() -> domain.edit(7L, req, limits()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("单个视频不能超过");
        verify(repository, never()).updateContent(any());
    }

    @Test
    void serverReportedFormatCannotChangeMediaType() {
        when(repository.findByNo(7L, "M1")).thenReturn(storedVideo());
        when(fileApi.verify("https://cdn/old.mp4"))
                .thenReturn(new MaterialFileMeta("old.mp4", 512L, "image/png"));
        MaterialEditReq req = editRequest();
        req.setFormat("mp4");

        assertThatThrownBy(() -> domain.edit(7L, req, limits()))
                .isInstanceOf(BusinessException.class).hasMessage("视频格式仅支持 MP4");
        verify(repository, never()).updateContent(any());
    }

    @Test
    void imageEditDoesNotStoreVideoOnlyAttributes() {
        MaterialDTO image = storedVideo();
        image.setMediaType(MaterialMediaType.IMAGE);
        image.setSource(MaterialSource.LOCAL);
        image.setUrl("https://cdn/image.png");
        when(repository.findByNo(7L, "M1")).thenReturn(image);
        when(fileApi.verify(image.getUrl())).thenReturn(new MaterialFileMeta("image.png", 512L, "image/png"));
        when(repository.updateContent(any())).thenReturn(1);
        MaterialEditReq req = editRequest();
        req.setUrl(image.getUrl());
        req.setCoverUrl("video-cover.jpg");
        req.setDurationMs(2000);

        domain.edit(7L, req, limits());

        assertThat(image.getFormat()).isEqualTo("png");
        assertThat(image.getDurationMs()).isNull();
        assertThat(image.getCoverUrl()).isNull();
        verify(repository).updateContent(image);
    }

    @Test
    void duplicateDisplayNameGetsSuffixAndEmptyCoverClears() {
        MaterialDTO stored = prepareVideo();
        when(repository.listDisplayNames(7L)).thenReturn(List.of("original", "renamed"));
        when(repository.updateContent(any())).thenReturn(1);
        MaterialEditReq req = editRequest();
        req.setName("renamed");
        req.setCoverUrl("");

        domain.edit(7L, req, limits());

        assertThat(stored.getName()).isEqualTo("renamed(1)");
        assertThat(stored.getCoverUrl()).isEmpty();
        verify(repository).updateContent(stored);
    }

    @Test
    void concurrentlyDeletedMaterialFailsInsteadOfReportingSuccess() {
        prepareVideo();
        assertThatThrownBy(() -> domain.edit(7L, editRequest(), limits()))
                .isInstanceOf(BusinessException.class).hasMessage("素材不存在");
    }

    @Test
    void concurrentDuplicateUrlBecomesBusinessError() {
        prepareVideo();
        when(repository.updateContent(any())).thenThrow(new DuplicateKeyException("account_url"));

        assertThatThrownBy(() -> domain.edit(7L, editRequest(), limits()))
                .isInstanceOf(BusinessException.class).hasMessage("素材已存在");
    }

    private MaterialDTO prepareVideo() {
        MaterialDTO stored = storedVideo();
        when(repository.findByNo(7L, "M1")).thenReturn(stored);
        when(fileApi.verify(stored.getUrl())).thenReturn(new MaterialFileMeta("old.mp4", 512L, "video/mp4"));
        return stored;
    }

    private MaterialDTO storedVideo() {
        return MaterialDTO.builder().id(81L).accountId(7L).materialNo("M1")
                .source(MaterialSource.LOCAL).mediaType(MaterialMediaType.VIDEO).sourceBizNo("origin")
                .name("original").url("https://cdn/old.mp4").format("mp4").sizeBytes(128L)
                .width(1920).height(1080).durationMs(10000).coverUrl("cover.jpg")
                .createTime(LocalDateTime.of(2026, 10, 22, 10, 0)).build();
    }

    private MaterialEditReq editRequest() {
        MaterialEditReq req = new MaterialEditReq();
        req.setMaterialNo("M1");
        req.setUrl("https://cdn/old.mp4");
        return req;
    }

    private MaterialLimits limits() {
        return new MaterialLimits(100, 1024L, 1024L, 60, 10, 10);
    }
}
