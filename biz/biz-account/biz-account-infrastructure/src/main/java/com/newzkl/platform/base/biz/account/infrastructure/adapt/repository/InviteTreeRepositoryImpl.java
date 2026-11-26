package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.repository.InviteTreeRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.InviteTreeDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.InviteTreeDO;
import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;
import com.newzkl.platform.base.biz.account.model.invitetree.req.InviteTreeQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 邀请树仓储实现
 *
 * @author noah
 */
@Repository("accountInviteTreeRepositoryImpl")
@RequiredArgsConstructor
public class InviteTreeRepositoryImpl implements InviteTreeRepository {

    private final InviteTreeDAO inviteTreeDAO;

    @Override
    public boolean existsByDescendant(Long descendantAccountId) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setDescendantId(descendantAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        return inviteTreeDAO.exists(inviteTreeDAO.getLw(query));
    }

    @Override
    public boolean existsEdge(Long ancestorAccountId, Long descendantAccountId) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setAncestorId(ancestorAccountId);
        query.setDescendantId(descendantAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        return inviteTreeDAO.exists(inviteTreeDAO.getLw(query));
    }

    @Override
    public List<InviteTreeDTO> listAncestors(Long descendantAccountId, int maxDepth) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setDescendantId(descendantAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        query.setMaxDepth(maxDepth);
        List<InviteTreeDO> edgeList = inviteTreeDAO
                .selectList(inviteTreeDAO.getLw(query).orderByAsc(InviteTreeDO::getDepth));
        return TransferUtils.transfers(edgeList, InviteTreeDTO::new);
    }

    @Override
    public List<InviteTreeDTO> listDescendants(Long ancestorAccountId, int minDepth, int maxDepth) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setAncestorId(ancestorAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        query.setMinDepth(minDepth);
        query.setMaxDepth(maxDepth);
        List<InviteTreeDO> edgeList = inviteTreeDAO
                .selectList(inviteTreeDAO.getLw(query).orderByAsc(InviteTreeDO::getDepth));
        return TransferUtils.transfers(edgeList, InviteTreeDTO::new);
    }

    @Override
    public long countDescendants(Long ancestorAccountId, int minDepth, int maxDepth) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setAncestorId(ancestorAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        query.setMinDepth(minDepth);
        query.setMaxDepth(maxDepth);
        return inviteTreeDAO.selectCount(inviteTreeDAO.getLw(query));
    }

    @Override
    public List<InviteTreeDTO> pageDescendants(Long ancestorAccountId, int minDepth, int maxDepth,
                                               long pageNo, int pageSize) {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setAncestorId(ancestorAccountId);
        query.setEnable(CommonEnum.YesOrNo.YES);
        query.setMinDepth(minDepth);
        query.setMaxDepth(maxDepth);
        // 明细口径: 按绑定时间倒序, 与被邀明细页既有排序一致
        Page<InviteTreeDO> page = inviteTreeDAO.selectPage(new Page<>(pageNo, pageSize),
                inviteTreeDAO.getLw(query).orderByDesc(InviteTreeDO::getCreateTime));
        return TransferUtils.transfers(page.getRecords(), InviteTreeDTO::new);
    }

    @Override
    public Map<Long, Long> countDescendantGroupByAncestor(List<Long> ancestorAccountIdList, int depth) {
        if (CollUtil.isEmpty(ancestorAccountIdList)) {
            return Map.of();
        }
        QueryWrapper<InviteTreeDO> wrapper = new QueryWrapper<InviteTreeDO>()
                .select("ancestor_id", "COUNT(*) AS cnt")
                .in("ancestor_id", ancestorAccountIdList)
                .eq("depth", depth)
                .eq("enable", CommonEnum.YesOrNo.YES.getCode())
                .groupBy("ancestor_id");
        List<Map<String, Object>> rows = inviteTreeDAO.selectMaps(wrapper);
        Map<Long, Long> countMap = new HashMap<>(rows.size());
        for (Map<String, Object> row : rows) {
            Object ancestorId = row.get("ancestor_id");
            Object cnt = row.get("cnt");
            if (Objects.nonNull(ancestorId) && Objects.nonNull(cnt)) {
                countMap.put(Long.valueOf(ancestorId.toString()), Long.valueOf(cnt.toString()));
            }
        }
        return countMap;
    }

    @Override
    public void insertEdges(List<InviteTreeDTO> edges) {
        if (CollUtil.isEmpty(edges)) {
            return;
        }
        for (InviteTreeDTO edge : edges) {
            InviteTreeDO inviteTreeDO = TransferUtils.transfer(edge, InviteTreeDO::new);
            inviteTreeDO.setEnable(CommonEnum.YesOrNo.YES);
            inviteTreeDAO.insert(inviteTreeDO);
        }
    }
}
