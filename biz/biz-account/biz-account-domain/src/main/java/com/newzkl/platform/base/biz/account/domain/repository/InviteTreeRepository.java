package com.newzkl.platform.base.biz.account.domain.repository;

import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;

import java.util.List;
import java.util.Map;

/**
 * 邀请树仓储端口
 *
 * <p>邀请关系闭包表 (invite_tree) 的持久化契约, 方法均为单一持久化动作; 多动作编排上移领域服务</p>
 *
 * @author noah
 */
public interface InviteTreeRepository {

    /**
     * 后代账号是否已在树中 (存在任一启用边)
     *
     * @param descendantAccountId 后代账号id
     * @return true=已在树中
     */
    boolean existsByDescendant(Long descendantAccountId);

    /**
     * 指定祖先到后代的一条启用边是否存在
     *
     * @param ancestorAccountId   祖先账号id
     * @param descendantAccountId 后代账号id
     * @return true=边存在
     */
    boolean existsEdge(Long ancestorAccountId, Long descendantAccountId);

    /**
     * 后代账号的祖先链, 按深度升序
     *
     * @param descendantAccountId 后代账号id
     * @param maxDepth            深度上限(含), 超深链截断
     * @return 祖先边列表, 无链返回空集合
     */
    List<InviteTreeDTO> listAncestors(Long descendantAccountId, int maxDepth);

    /**
     * 祖先账号的后代边列表, 深度区间过滤, 按深度升序
     *
     * @param ancestorAccountId 祖先账号id
     * @param minDepth          深度下限(含)
     * @param maxDepth          深度上限(含)
     * @return 后代边列表, 无返回空集合
     */
    List<InviteTreeDTO> listDescendants(Long ancestorAccountId, int minDepth, int maxDepth);

    /**
     * 祖先账号的后代计数, 深度区间过滤
     *
     * @param ancestorAccountId 祖先账号id
     * @param minDepth          深度下限(含)
     * @param maxDepth          深度上限(含)
     * @return 后代边数量
     */
    long countDescendants(Long ancestorAccountId, int minDepth, int maxDepth);

    /**
     * 祖先账号的后代分页, 按绑定时间倒序
     *
     * @param ancestorAccountId 祖先账号id
     * @param minDepth          深度下限(含)
     * @param maxDepth          深度上限(含)
     * @param pageNo            当前页 (1 起)
     * @param pageSize          每页数量
     * @return 后代边列表 (含边创建时间), 无返回空集合
     */
    List<InviteTreeDTO> pageDescendants(Long ancestorAccountId, int minDepth, int maxDepth, long pageNo, int pageSize);

    /**
     * 祖先集合的直推 (depth=1) 后代计数, 按祖先分组
     *
     * @param ancestorAccountIdList 祖先账号id集合
     * @param depth                 固定深度
     * @return 祖先账号id → 该深度的后代数量, 无匹配祖先返回空集合
     */
    Map<Long, Long> countDescendantGroupByAncestor(List<Long> ancestorAccountIdList, int depth);

    /**
     * 批量插入树边 (绑定落库, 启用状态由实现补默认值)
     *
     * @param edges 树边列表, 非空
     */
    void insertEdges(List<InviteTreeDTO> edges);
}
