package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.domain.material.impl.MaterialDomainImpl;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 素材审核状态流转回归
 */
class MaterialAuditStateTest {

    private final MaterialRepository repository = mock(MaterialRepository.class);
    private final MaterialRelationRepository relations = mock(MaterialRelationRepository.class);
    private final MaterialDomain domain = new MaterialDomainImpl(repository, mock(MaterialFileApi.class), relations,
            mock(SpuInfoApi.class),
            mock(com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository.class), mock(MessageApi.class), mock(FolderApi.class));

    @Test
    void adminPassRecordsTimeAndClearsOldReason() {
        when(repository.list(any())).thenReturn(List.of(material(AuditEnum.State.AUDITING)));
        when(repository.updateAuditState(eq(11L), eq(AuditEnum.State.SUCCESS),
                eq(List.of(AuditEnum.State.AUDITING)), any(LocalDateTime.class), isNull())).thenReturn(1);

        domain.passAudit(11L);

        verify(repository).updateAuditState(eq(11L), eq(AuditEnum.State.SUCCESS),
                eq(List.of(AuditEnum.State.AUDITING)), any(LocalDateTime.class), isNull());
    }

    @Test
    void rejectedVideoCannotBeRejectedAgain() {
        when(repository.list(any())).thenReturn(List.of(material(AuditEnum.State.FAIL)));
        when(repository.updateAuditState(any(), any(), anyList(), any(), any())).thenReturn(0);

        assertThatThrownBy(() -> domain.refuseAudit(11L, "重复审核"))
                .isInstanceOf(BusinessException.class).hasMessage("素材审核状态已变化");
    }

    @Test
    void productPassOnlyChangesCurrentlyLinkedMaterials() {
        MaterialDTO draft = material(AuditEnum.State.CUSTOM);
        MaterialDTO approved = material(AuditEnum.State.SUCCESS);
        approved.setId(22L);
        when(relations.list(any())).thenReturn(List.of(
                MaterialRelationDTO.builder().materialId(11L).bizId(9L).build(),
                MaterialRelationDTO.builder().materialId(22L).bizId(9L).build()));
        when(repository.list(any())).thenReturn(List.of(draft, approved));
        when(repository.updateAuditState(eq(11L), eq(AuditEnum.State.SUCCESS), anyList(),
                any(LocalDateTime.class), isNull())).thenReturn(1);

        domain.passSpuVideos(9L);

        verify(repository).updateAuditState(eq(11L), eq(AuditEnum.State.SUCCESS),
                eq(List.of(AuditEnum.State.CUSTOM, AuditEnum.State.AUDITING, AuditEnum.State.FAIL)),
                any(LocalDateTime.class), isNull());
        verify(repository, never()).updateAuditState(eq(22L), any(), anyList(), any(), any());
    }

    private MaterialDTO material(AuditEnum.State state) {
        return MaterialDTO.builder().id(11L).accountId(7L).materialNo("M1")
                .bizType(MaterialEnum.BizType.SPU_VIDEO).mediaType(MaterialEnum.MediaType.VIDEO)
                .auditState(state).build();
    }
}
