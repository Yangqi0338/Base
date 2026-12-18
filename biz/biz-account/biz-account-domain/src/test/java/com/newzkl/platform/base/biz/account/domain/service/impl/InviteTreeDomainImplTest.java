package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.InviteTreeRepository;
import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code InviteTreeDomainImpl} 邀请树绑定与查询测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库。覆盖正常挂链(祖先链整体下移一代)、
 * 根节点嫁接(邀请人及其祖先链对被邀请人已有子树整棵补边)、自邀拒绝、成环拒绝、
 * 重复绑定拒绝、账号不存在拒绝与祖先链/后代/计数的委托读
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("邀请树绑定与查询")
class InviteTreeDomainImplTest {

    private static final Long ROOT = 100L;
    private static final Long INVITER = 200L;
    private static final Long INVITEE = 300L;
    private static final Long CHILD_B = 301L;
    private static final Long CHILD_C = 302L;
    private static final Long CHILD_D = 303L;
    private static final Long CHILD_F = 304L;

    @Mock
    private InviteTreeRepository inviteTreeRepository;

    @Mock
    private AccountRepository accountRepository;

    private InviteTreeDomainImpl inviteTreeDomain;

    @BeforeEach
    void setUp() {
        inviteTreeDomain = new InviteTreeDomainImpl(inviteTreeRepository, accountRepository);
    }

    /**
     * 构造树上已有的一条边
     *
     * @param ancestorId   祖先账号id
     * @param descendantId 后代账号id
     * @param depth        深度
     * @return 树边DTO
     */
    private InviteTreeDTO edge(Long ancestorId, Long descendantId, int depth) {
        return InviteTreeDTO.builder()
                .ancestorId(ancestorId)
                .descendantId(descendantId)
                .depth(depth)
                .build();
    }

    /**
     * 桩: 账号存在且启用 (邀请人与被邀请人共用)
     */
    private void stubAccountExists() {
        when(accountRepository.findIdList(any())).thenReturn(List.of(INVITEE));
    }

    /**
     * 断言一条落库边的三元组
     *
     * @param actual       实际落库边
     * @param ancestorId   期望祖先账号id
     * @param descendantId 期望后代账号id
     * @param depth        期望深度
     */
    private void assertEdge(InviteTreeDTO actual, Long ancestorId, Long descendantId, int depth) {
        assertEquals(ancestorId, actual.getAncestorId());
        assertEquals(descendantId, actual.getDescendantId());
        assertEquals(depth, actual.getDepth());
    }

    @Test
    @DisplayName("正常挂链: 复制邀请人祖先链整体下移一代并加直推边")
    void shouldCopyAncestorChainWithDepthPlusOneOnBind() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        stubAccountExists();
        when(inviteTreeRepository.listAncestors(eq(INVITER), anyInt()))
                .thenReturn(List.of(edge(ROOT, INVITER, 1)));

        inviteTreeDomain.bind(INVITEE, INVITER);

        ArgumentCaptor<List<InviteTreeDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(inviteTreeRepository).insertEdges(captor.capture());
        List<InviteTreeDTO> edges = captor.getValue();
        assertEquals(2, edges.size(), "祖先链一条 + 直推一条");
        assertEquals(ROOT, edges.get(0).getAncestorId());
        assertEquals(INVITEE, edges.get(0).getDescendantId());
        assertEquals(2, edges.get(0).getDepth(), "祖先边深度 +1");
        assertEquals(INVITER, edges.get(1).getAncestorId());
        assertEquals(INVITEE, edges.get(1).getDescendantId());
        assertEquals(1, edges.get(1).getDepth(), "直推边深度固定 1");
    }

    @Test
    @DisplayName("根节点嫁接: 邀请人无上级时对被邀请人子树整棵补边")
    void shouldGraftWholeSubtreeWhenInviteeIsRoot() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        stubAccountExists();
        when(inviteTreeRepository.listAncestors(eq(INVITER), anyInt())).thenReturn(List.of());
        when(inviteTreeRepository.listDescendants(eq(INVITEE), anyInt(), anyInt())).thenReturn(List.of(
                edge(INVITEE, CHILD_B, 1), edge(INVITEE, CHILD_C, 2),
                edge(INVITEE, CHILD_D, 3), edge(INVITEE, CHILD_F, 2)));

        inviteTreeDomain.bind(INVITEE, INVITER);

        ArgumentCaptor<List<InviteTreeDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(inviteTreeRepository).insertEdges(captor.capture());
        List<InviteTreeDTO> edges = captor.getValue();
        assertEquals(5, edges.size(), "直推一条 + 子树四条");
        assertEdge(edges.get(0), INVITER, INVITEE, 1);
        assertEdge(edges.get(1), INVITER, CHILD_B, 2);
        assertEdge(edges.get(2), INVITER, CHILD_C, 3);
        assertEdge(edges.get(3), INVITER, CHILD_D, 4);
        assertEdge(edges.get(4), INVITER, CHILD_F, 3);
    }

    @Test
    @DisplayName("根节点嫁接: 邀请人有上级时祖先链同样对子树整棵补边")
    void shouldGraftSubtreeWithInviterAncestorChain() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        stubAccountExists();
        when(inviteTreeRepository.listAncestors(eq(INVITER), anyInt()))
                .thenReturn(List.of(edge(ROOT, INVITER, 1)));
        when(inviteTreeRepository.listDescendants(eq(INVITEE), anyInt(), anyInt())).thenReturn(List.of(
                edge(INVITEE, CHILD_B, 1), edge(INVITEE, CHILD_C, 2),
                edge(INVITEE, CHILD_D, 3), edge(INVITEE, CHILD_F, 2)));

        inviteTreeDomain.bind(INVITEE, INVITER);

        ArgumentCaptor<List<InviteTreeDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(inviteTreeRepository).insertEdges(captor.capture());
        List<InviteTreeDTO> edges = captor.getValue();
        assertEquals(10, edges.size(), "祖先链+直推对被邀请人两条, 子树四节点各两条");
        assertEdge(edges.get(0), ROOT, INVITEE, 2);
        assertEdge(edges.get(1), INVITER, INVITEE, 1);
        assertEdge(edges.get(2), INVITER, CHILD_B, 2);
        assertEdge(edges.get(3), ROOT, CHILD_B, 3);
        assertEdge(edges.get(4), INVITER, CHILD_C, 3);
        assertEdge(edges.get(5), ROOT, CHILD_C, 4);
        assertEdge(edges.get(6), INVITER, CHILD_D, 4);
        assertEdge(edges.get(7), ROOT, CHILD_D, 5);
        assertEdge(edges.get(8), INVITER, CHILD_F, 3);
        assertEdge(edges.get(9), ROOT, CHILD_F, 4);
    }

    @Test
    @DisplayName("被邀请人无子树: 落库与纯新叶子完全一致")
    void shouldKeepLeafBehaviorWhenInviteeHasNoSubtree() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        stubAccountExists();
        when(inviteTreeRepository.listAncestors(eq(INVITER), anyInt())).thenReturn(List.of());
        when(inviteTreeRepository.listDescendants(eq(INVITEE), anyInt(), anyInt())).thenReturn(List.of());

        inviteTreeDomain.bind(INVITEE, INVITER);

        ArgumentCaptor<List<InviteTreeDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(inviteTreeRepository).insertEdges(captor.capture());
        List<InviteTreeDTO> edges = captor.getValue();
        assertEquals(1, edges.size(), "仅直推一条");
        assertEdge(edges.get(0), INVITER, INVITEE, 1);
    }

    @Test
    @DisplayName("自邀被拒绝, 不触发任何树操作")
    void shouldRejectSelfInvite() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> inviteTreeDomain.bind(INVITEE, INVITEE));

        assertEquals(AccountErrorCode.INVITE_TREE_CYCLE.getCode(), exception.getCode());
        verify(inviteTreeRepository, never()).insertEdges(any());
    }

    @Test
    @DisplayName("成环被拒绝: 邀请人已是自己的后代")
    void shouldRejectCycleBind() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        // bind(INVITEE, INVITER) 反向边 (ancestor=INVITEE, descendant=INVITER) 存在即成环
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> inviteTreeDomain.bind(INVITEE, INVITER));

        assertEquals(AccountErrorCode.INVITE_TREE_CYCLE.getCode(), exception.getCode());
        verify(inviteTreeRepository, never()).insertEdges(any());
    }

    @Test
    @DisplayName("重复绑定被拒绝: 被邀请人已在树中")
    void shouldRejectAlreadyBound() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> inviteTreeDomain.bind(INVITEE, INVITER));

        assertEquals(AccountErrorCode.INVITE_TREE_BOUND.getCode(), exception.getCode());
        verify(inviteTreeRepository, never()).insertEdges(any());
    }

    @Test
    @DisplayName("邀请人不存在或被停用时拒绝绑定")
    void shouldRejectWhenInviterMissingOrDisabled() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        when(accountRepository.findIdList(any())).thenReturn(List.of());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> inviteTreeDomain.bind(INVITEE, INVITER));

        assertEquals(AccountErrorCode.NO_EXIST.getCode(), exception.getCode());
        verify(inviteTreeRepository, never()).insertEdges(any());
    }

    @Test
    @DisplayName("被邀请人账号不存在时拒绝绑定")
    void shouldRejectWhenInviteeMissing() {
        when(inviteTreeRepository.existsByDescendant(INVITEE)).thenReturn(false);
        when(inviteTreeRepository.existsEdge(INVITEE, INVITER)).thenReturn(false);
        when(accountRepository.findIdList(any()))
                .thenReturn(List.of(INVITER))
                .thenReturn(List.of());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> inviteTreeDomain.bind(INVITEE, INVITER));

        assertEquals(AccountErrorCode.NO_EXIST.getCode(), exception.getCode());
        verify(inviteTreeRepository, never()).insertEdges(any());
    }

    @Test
    @DisplayName("祖先链按深度升序返回账号id")
    void shouldReturnAncestorIdsInDepthOrder() {
        when(inviteTreeRepository.listAncestors(INVITEE, 4))
                .thenReturn(List.of(edge(INVITER, INVITEE, 1), edge(ROOT, INVITEE, 2)));

        List<Long> ancestors = inviteTreeDomain.ancestors(INVITEE, 4);

        assertEquals(List.of(INVITER, ROOT), ancestors);
    }

    @Test
    @DisplayName("无树账号祖先链返回空集")
    void shouldReturnEmptyAncestorsForMissingAccount() {
        assertEquals(List.of(), inviteTreeDomain.ancestors(null, 4));
    }

    @Test
    @DisplayName("后代查询按深度升序返回账号id")
    void shouldReturnDescendantIdsInDepthOrder() {
        when(inviteTreeRepository.listDescendants(ROOT, 1, 2))
                .thenReturn(List.of(edge(ROOT, INVITER, 1), edge(ROOT, INVITEE, 2)));

        List<Long> descendants = inviteTreeDomain.descendants(ROOT, 1, 2);

        assertEquals(List.of(INVITER, INVITEE), descendants);
    }

    @Test
    @DisplayName("团队计数委托仓储并透传深度区间")
    void shouldDelegateCountDescendants() {
        when(inviteTreeRepository.countDescendants(anyLong(), anyInt(), anyInt())).thenReturn(7L);

        long count = inviteTreeDomain.countDescendants(ROOT, 1, 4);

        assertEquals(7L, count);
        verify(inviteTreeRepository).countDescendants(ROOT, 1, 4);
    }

    @Test
    @DisplayName("后代分页: 透传深度区间, 分页参数空/非法兜底 1/10")
    void shouldDelegatePageDescendantsWithDefaults() {
        when(inviteTreeRepository.pageDescendants(eq(ROOT), eq(1), eq(1), eq(1L), eq(10)))
                .thenReturn(List.of(edge(ROOT, INVITER, 1)));

        List<InviteTreeDTO> edges = inviteTreeDomain.pageDescendants(ROOT, 1, 1, null, null);

        assertEquals(List.of(INVITER), edges.stream().map(InviteTreeDTO::getDescendantId).toList());
        verify(inviteTreeRepository).pageDescendants(ROOT, 1, 1, 1L, 10);
    }

    @Test
    @DisplayName("后代分页: 账号为空或深度区间非法返回空集且不出库")
    void shouldReturnEmptyPageOnInvalidArgs() {
        assertEquals(List.of(), inviteTreeDomain.pageDescendants(null, 1, 1, 1, 10));
        assertEquals(List.of(), inviteTreeDomain.pageDescendants(ROOT, 0, 1, 1, 10));
        assertEquals(List.of(), inviteTreeDomain.pageDescendants(ROOT, 2, 1, 1, 10));
        verify(inviteTreeRepository, never()).pageDescendants(any(), anyInt(), anyInt(), anyLong(), anyInt());
    }

    @Test
    @DisplayName("批量直推计数: 透传账号集合与固定深度")
    void shouldDelegateDirectInviteeCounts() {
        when(inviteTreeRepository.countDescendantGroupByAncestor(List.of(ROOT, INVITER), 1))
                .thenReturn(java.util.Map.of(ROOT, 3L));

        java.util.Map<Long, Long> counts = inviteTreeDomain.directInviteeCounts(List.of(ROOT, INVITER), 1);

        assertEquals(3L, counts.get(ROOT));
        verify(inviteTreeRepository).countDescendantGroupByAncestor(List.of(ROOT, INVITER), 1);
    }

    @Test
    @DisplayName("批量直推计数: 空集合或深度非法返回空集且不出库")
    void shouldReturnEmptyCountsOnInvalidArgs() {
        assertEquals(java.util.Map.of(), inviteTreeDomain.directInviteeCounts(null, 1));
        assertEquals(java.util.Map.of(), inviteTreeDomain.directInviteeCounts(List.of(), 1));
        assertEquals(java.util.Map.of(), inviteTreeDomain.directInviteeCounts(List.of(ROOT), 0));
        verify(inviteTreeRepository, never()).countDescendantGroupByAncestor(any(), anyInt());
    }
}
