package com.newzkl.platform.base.biz.account.domain.service;

import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;

import java.util.List;
import java.util.Map;

/**
 * 邀请树领域服务
 *
 * <p>邀请关系闭包表 (invite_tree) 的业务入口: 绑定新边(含防环校验)、按深度查祖先链与后代、
 * 团队计数。树以账号id为节点(端无关), 同一账号全端共享一条邀请链</p>
 *
 * @author noah
 */
public interface InviteTreeDomain {

    /**
     * 绑定邀请关系: 被邀请人挂到邀请人下
     *
     * <p>落库内容 = 邀请人祖先链整体下移一代 + 直推边 (depth=1)。被邀请人是尚无上级的根
     * 且已持有子树时, 额外对子树整棵嫁接: 邀请人及其祖先链对子树每个节点补边,
     * 深度 = 到被邀请人的深度 + 子树内距离, 存量边与深度一律不动。
     * 防环三校验: 自邀拒绝、邀请人已在被邀请人子树内拒绝(反向边存在)、被邀请人已在树中拒绝(一人一条链)。
     * 分布式锁按被邀请人维度串行, 事务内一次性落全部边</p>
     *
     * @param descendantAccountId 被邀请人账号id
     * @param ancestorAccountId   邀请人账号id
     */
    void bind(Long descendantAccountId, Long ancestorAccountId);

    /**
     * 账号的祖先链账号id列表, 按深度升序
     *
     * @param accountId 账号id
     * @param maxDepth  最大追溯深度(含), 链深不足返回实际深度
     * @return 祖先账号id序列, 第 N 项=第 N 代邀请人; 无树/入参非法返回空集合
     */
    List<Long> ancestors(Long accountId, int maxDepth);

    /**
     * 账号的后代账号id列表, 深度区间过滤, 按深度升序
     *
     * @param ancestorAccountId 账号id(团队视角的本人)
     * @param minDepth          深度下限(含), 直推传 1
     * @param maxDepth          深度上限(含), 全团队传 {@code Integer.MAX_VALUE} 语义的足够大值
     * @return 后代账号id序列; 无团队/入参非法返回空集合
     */
    List<Long> descendants(Long ancestorAccountId, int minDepth, int maxDepth);

    /**
     * 账号的后代边分页, 深度区间过滤, 按绑定时间倒序
     *
     * @param ancestorAccountId 账号id(团队视角的本人)
     * @param minDepth          深度下限(含), 直推传 1
     * @param maxDepth          深度上限(含)
     * @param pageNo            当前页 (空/小于 1 取 1)
     * @param pageSize          每页数量 (空/小于 1 取 10)
     * @return 后代边列表 (含边创建时间=绑定时间), 无团队/入参非法返回空集合
     */
    List<InviteTreeDTO> pageDescendants(Long ancestorAccountId, int minDepth, int maxDepth, Integer pageNo, Integer pageSize);

    /**
     * 账号集合的固定深度后代计数, 按账号分组
     *
     * @param ancestorAccountIdList 账号id集合(团队视角的本人)
     * @param depth                 固定深度 (直推传 1)
     * @return 账号id → 该深度后代数量, 无团队/入参非法返回空集合
     */
    Map<Long, Long> directInviteeCounts(List<Long> ancestorAccountIdList, int depth);

    /**
     * 账号的后代计数, 深度区间过滤
     *
     * @param ancestorAccountId 账号id(团队视角的本人)
     * @param minDepth          深度下限(含)
     * @param maxDepth          深度上限(含)
     * @return 后代数量; 入参非法返回 0
     */
    long countDescendants(Long ancestorAccountId, int minDepth, int maxDepth);
}
