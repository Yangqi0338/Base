package com.newzkl.platform.base.biz.account.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.InviteTreeRepository;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 邀请树领域服务实现
 *
 * <p>绑定流程: 参数与防环校验 → 双方账号存在且启用校验 → 复制邀请人祖先链下移一代 →
 * 被邀请人已有子树(根节点补绑上级)时对子树整棵补边 → 一次性落库。校验语义见 {@link InviteTreeDomain#bind}</p>
 *
 * @author noah
 */
@Service("accountInviteTreeDomainImpl")
@RequiredArgsConstructor
public class InviteTreeDomainImpl implements InviteTreeDomain {

    /**
     * 祖先链复制深度上限
     * @ext 防脏数据无限扩散, 业务邀请链深度远小于该值
     */
    private static final int MAX_CHAIN_DEPTH = 32;

    private final InviteTreeRepository inviteTreeRepository;
    private final AccountRepository accountRepository;

    @Override
    @DistributedLock(key = "'invite-tree:bind:' + #descendantAccountId", waitTime = 10, leaseTime = 30)
    @Transactional(rollbackFor = Exception.class)
    public void bind(Long descendantAccountId, Long ancestorAccountId) {
        ThrowsException.isTrue(descendantAccountId == null || ancestorAccountId == null,
                AccountErrorCode.PARAM_ERROR, "账号ID不能为空");
        // 自邀即环
        ThrowsException.isTrue(descendantAccountId.equals(ancestorAccountId), AccountErrorCode.INVITE_TREE_CYCLE);
        // 一人一条链: 已在树中不可重复绑定
        ThrowsException.isTrue(inviteTreeRepository.existsByDescendant(descendantAccountId),
                AccountErrorCode.INVITE_TREE_BOUND);
        // 成环: 被邀请人的子树已包含邀请人(反向边存在)
        ThrowsException.isTrue(inviteTreeRepository.existsEdge(descendantAccountId, ancestorAccountId),
                AccountErrorCode.INVITE_TREE_CYCLE);
        assertAccountEnabled(ancestorAccountId);
        assertAccountEnabled(descendantAccountId);

        // 邀请人祖先链整体下移一代, 再补直推边
        List<InviteTreeDTO> parentChain = inviteTreeRepository.listAncestors(ancestorAccountId, MAX_CHAIN_DEPTH);
        // 被邀请人已有子树(根节点补绑上级)的子树边, 深度=子树内距离
        List<InviteTreeDTO> childEdgeList = inviteTreeRepository.listDescendants(descendantAccountId, 1, MAX_CHAIN_DEPTH);
        List<InviteTreeDTO> edges = new ArrayList<>((CollUtil.size(parentChain) + 1) * (childEdgeList.size() + 1));
        for (InviteTreeDTO ancestor : parentChain) {
            edges.add(InviteTreeDTO.builder()
                    .ancestorId(ancestor.getAncestorId())
                    .descendantId(descendantAccountId)
                    .depth(ancestor.getDepth() + 1)
                    .build());
        }
        edges.add(InviteTreeDTO.builder()
                .ancestorId(ancestorAccountId)
                .descendantId(descendantAccountId)
                .depth(1)
                .build());
        // 子树嫁接: 邀请人及其祖先链对子树整棵补边, 深度=到被邀请人的深度+子树内距离, 存量边与深度不动
        for (InviteTreeDTO childEdge : childEdgeList) {
            int childDepth = childEdge.getDepth();
            edges.add(InviteTreeDTO.builder()
                    .ancestorId(ancestorAccountId)
                    .descendantId(childEdge.getDescendantId())
                    .depth(childDepth + 1)
                    .build());
            for (InviteTreeDTO ancestor : parentChain) {
                edges.add(InviteTreeDTO.builder()
                        .ancestorId(ancestor.getAncestorId())
                        .descendantId(childEdge.getDescendantId())
                        .depth(ancestor.getDepth() + 1 + childDepth)
                        .build());
            }
        }
        inviteTreeRepository.insertEdges(edges);
    }

    @Override
    public List<Long> ancestors(Long accountId, int maxDepth) {
        if (accountId == null || maxDepth <= 0) {
            return List.of();
        }
        return inviteTreeRepository.listAncestors(accountId, maxDepth)
                .stream()
                .map(InviteTreeDTO::getAncestorId)
                .toList();
    }

    @Override
    public List<Long> descendants(Long ancestorAccountId, int minDepth, int maxDepth) {
        if (ancestorAccountId == null || minDepth <= 0 || maxDepth < minDepth) {
            return List.of();
        }
        return inviteTreeRepository.listDescendants(ancestorAccountId, minDepth, maxDepth)
                .stream()
                .map(InviteTreeDTO::getDescendantId)
                .toList();
    }

    @Override
    public List<InviteTreeDTO> pageDescendants(Long ancestorAccountId, int minDepth, int maxDepth,
                                               Integer pageNo, Integer pageSize) {
        if (ancestorAccountId == null || minDepth <= 0 || maxDepth < minDepth) {
            return List.of();
        }
        return inviteTreeRepository.pageDescendants(ancestorAccountId, minDepth, maxDepth,
                Objects.isNull(pageNo) || pageNo < 1 ? 1 : pageNo,
                Objects.isNull(pageSize) || pageSize < 1 ? 10 : pageSize);
    }

    @Override
    public Map<Long, Long> directInviteeCounts(List<Long> ancestorAccountIdList, int depth) {
        if (ancestorAccountIdList == null || ancestorAccountIdList.isEmpty() || depth <= 0) {
            return Map.of();
        }
        return inviteTreeRepository.countDescendantGroupByAncestor(ancestorAccountIdList, depth);
    }

    @Override
    public long countDescendants(Long ancestorAccountId, int minDepth, int maxDepth) {
        if (ancestorAccountId == null || minDepth <= 0 || maxDepth < minDepth) {
            return 0L;
        }
        return inviteTreeRepository.countDescendants(ancestorAccountId, minDepth, maxDepth);
    }

    /**
     * 账号存在且启用校验 (任一端存在启用行即通过, 树节点端无关)
     *
     * @param accountId 账号id
     */
    private void assertAccountEnabled(Long accountId) {
        AccountQuery query = new AccountQuery();
        query.setIdList(List.of(accountId));
        query.setState(AccountEnum.State.ENABLE);
        ThrowsException.isTrue(CollUtil.isEmpty(accountRepository.findIdList(query)),
                AccountErrorCode.NO_EXIST);
    }
}
