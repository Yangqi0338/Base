package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.account.infrastructure.dao.MemberDAO;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao.IdGeneratorMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberNoStockImplTest {
    private final IdGeneratorMapper ledger = mock(IdGeneratorMapper.class);
    private final MemberDAO members = mock(MemberDAO.class);
    private final MemberNoStockImpl stock = new MemberNoStockImpl(ledger, members);

    @AfterEach
    void clear() {
        TransactionSynchronizationManager.clear();
    }

    @Test
    void startupUsesOnlyLedgerAndSeparatesWidths() {
        when(ledger.memberNumbersAfter("")).thenReturn(List.of("U22222", "U88888"));
        stock.restore();
        assertFalse(stock.tryTake("U22222"));
        assertTrue(stock.tryTake("U222222"));
        assertFalse(stock.tryTake("U222222"));
        verifyNoInteractions(members);
    }

    @Test
    void rolledBackAllocationIsReleased() {
        TransactionSynchronizationManager.initSynchronization();
        assertTrue(stock.tryTake("U88888"));
        stock.confirm("U88888");
        TransactionSynchronizationManager.getSynchronizations().forEach(callback ->
                callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        assertTrue(stock.tryTake("U88888"));
        stock.synchronize();
        verify(ledger, never()).recordMemberNumbers(any());
    }

    @Test
    void onlyCommittedNumbersAreFlushedOnce() {
        TransactionSynchronizationManager.initSynchronization();
        assertTrue(stock.tryTake("U88888"));
        stock.confirm("U88888");
        stock.synchronize();
        verify(ledger, never()).recordMemberNumbers(any());
        var callbacks = TransactionSynchronizationManager.getSynchronizations();
        callbacks.forEach(TransactionSynchronization::afterCommit);
        callbacks.forEach(c -> c.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
        stock.synchronize();
        stock.synchronize();
        verify(ledger).recordMemberNumbers(argThat(rows -> rows.size() == 1 &&
                rows.getFirst().getGeneratorKey().equals("MEMBER_NO:U88888")));
        assertFalse(stock.tryTake("U88888"));
    }

    @Test
    void failedBatchIsRetriedAndRepairSkipsExistingNumbers() {
        when(ledger.memberNumbersAfter("")).thenReturn(List.of("UABCDE"));
        when(members.activeNumbersAfter("")).thenReturn(List.of("UABCDE", "U8K3M2"));
        doThrow(new IllegalStateException()).doReturn(1).when(ledger).recordMemberNumbers(any());
        stock.restore();
        assertThrows(IllegalStateException.class, stock::synchronize);
        stock.synchronize();
        assertFalse(stock.tryTake("U8K3M2"));
        verify(ledger, times(2)).recordMemberNumbers(argThat(rows -> rows.size() == 1 &&
                rows.getFirst().getGeneratorKey().equals("MEMBER_NO:U8K3M2")));
    }
}
