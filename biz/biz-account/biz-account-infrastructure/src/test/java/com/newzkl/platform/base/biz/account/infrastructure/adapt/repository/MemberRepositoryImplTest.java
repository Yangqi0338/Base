package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.account.infrastructure.dao.MemberDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.MemberDO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.utils.AutoFillFieldValueConfig;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.dromara.mpe.autotable.annotation.UniqueIndex;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberRepositoryImplTest {
    private final MemberDAO dao = mock(MemberDAO.class);
    private final MemberNoStockImpl stock = mock(MemberNoStockImpl.class);
    private final MemberRepositoryImpl repository = new MemberRepositoryImpl(dao, stock);

    @Test
    void uniqueIndexIncludesDeletedMembers() throws NoSuchFieldException {
        UniqueIndex index = MemberDO.class.getDeclaredField("memberNo").getAnnotation(UniqueIndex.class);
        assertNotNull(index);
        assertEquals("uk_member_no", index.name());
    }

    @Test
    void registrationConfirmsOnlyAutoFilledNumber() {
        try (var codes = mockStatic(BusinessCodeUtil.class); var security = mockStatic(SecurityUtils.class)) {
            AccountInfo info = mock(AccountInfo.class);
            security.when(SecurityUtils::getInfo).thenReturn(info);
            codes.when(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO))
                    .thenReturn("U8K3M2");
            AutoFillFieldValueConfig handler = new AutoFillFieldValueConfig();
            when(dao.insert(any(MemberDO.class))).thenAnswer(invocation -> {
                MemberDO row = invocation.getArgument(0);
                assertNull(row.getMemberNo());
                handler.insertFill(SystemMetaObject.forObject(row));
                return 1;
            });
            MemberVO member = new MemberVO();
            member.setId(17L);
            member.setMemberNo("U44444");
            assertEquals(17L, repository.memberSave(member));
            assertEquals("U8K3M2", member.getMemberNo());
            verify(dao).insert(any(MemberDO.class));
            verify(stock).confirm("U8K3M2");
            verifyNoMoreInteractions(stock);
            security.verify(SecurityUtils::getClient, never());
        }
    }

    @Test
    void registrationPropagatesMemberNoConflictWithoutRetry() {
        var conflict = new DuplicateKeyException("Duplicate entry for key 'member.uk_member_no'");
        when(dao.insert(any(MemberDO.class))).thenThrow(conflict);
        assertSame(conflict, assertThrows(DuplicateKeyException.class, () -> repository.memberSave(new MemberVO())));
        verify(dao).insert(any(MemberDO.class));
        verifyNoInteractions(stock);
    }

    @Test
    void primaryKeyConflictIsNotRetried() {
        try (var codes = mockStatic(BusinessCodeUtil.class)) {
            codes.when(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO)).thenReturn("U8K3M2");
            when(dao.insert(any(MemberDO.class))).thenThrow(new DuplicateKeyException("PRIMARY"));
            assertThrows(DuplicateKeyException.class, () -> repository.memberSave(new MemberVO()));
            verify(dao).insert(any(MemberDO.class));
        }
    }

    @Test
    void existingNumberIsStableAndMissingMemberDoesNotAllocate() {
        MemberDO member = new MemberDO();
        member.setMemberNo("U8K3M2");
        when(dao.selectById(17L)).thenReturn(member);
        assertEquals("U8K3M2", repository.ensureMemberNo(17L));
        assertNull(repository.ensureMemberNo(18L));
        verify(dao, never()).assignMemberNo(any(), any());
        verifyNoInteractions(stock);
    }

    @Test
    void backfillPropagatesMemberNoConflictWithoutRetryOrReread() {
        try (var codes = mockStatic(BusinessCodeUtil.class)) {
            codes.when(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO)).thenReturn("U22222");
            when(dao.selectById(17L)).thenReturn(new MemberDO());
            var conflict = new DuplicateKeyException("uk_member_no");
            when(dao.assignMemberNo(17L, "U22222")).thenThrow(conflict);
            assertSame(conflict, assertThrows(DuplicateKeyException.class, () -> repository.ensureMemberNo(17L)));
            codes.verify(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO));
            verify(dao).assignMemberNo(17L, "U22222");
            verify(dao, never()).currentMemberNo(any());
            verifyNoInteractions(stock);
        }
    }

    @Test
    void successfulBackfillConfirmsGeneratedNumber() {
        try (var codes = mockStatic(BusinessCodeUtil.class)) {
            codes.when(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO)).thenReturn("U33333");
            when(dao.selectById(17L)).thenReturn(new MemberDO());
            when(dao.assignMemberNo(17L, "U33333")).thenReturn(1);
            assertEquals("U33333", repository.ensureMemberNo(17L));
            verify(dao, never()).currentMemberNo(any());
            verify(stock).confirm("U33333");
            verifyNoMoreInteractions(stock);
        }
    }

    @Test
    void concurrentBackfillReturnsWinningNumber() {
        try (var codes = mockStatic(BusinessCodeUtil.class)) {
            codes.when(() -> BusinessCodeUtil.generate(BusinessType.MEMBER_NO)).thenReturn("U8K3M2");
            when(dao.selectById(17L)).thenReturn(new MemberDO());
            when(dao.currentMemberNo(17L)).thenReturn("U22222");
            assertEquals("U22222", repository.ensureMemberNo(17L));
            verify(dao).assignMemberNo(17L, "U8K3M2");
            verifyNoInteractions(stock);
        }
    }

    @Test
    void editsCannotReplaceMemberNo() {
        MemberVO member = new MemberVO();
        member.setMemberNo("U8K3M2");
        repository.memberEdit(member);
        verify(dao).updateById(org.mockito.ArgumentMatchers.<MemberDO>argThat(row -> row.getMemberNo() == null));
    }
}
