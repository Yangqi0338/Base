package com.newzkl.platform.base.biz.user.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserInteractionRepository;
import com.newzkl.platform.base.biz.user.domain.service.UserInteractionDomain;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum.ActionTypeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum.TargetTypeEnum;
import com.newzkl.platform.base.biz.user.model.interaction.query.BatchInteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.res.BatchInteractionResult;
import com.newzkl.platform.base.biz.user.model.interaction.vo.InteractionRPCRes;
import com.newzkl.platform.base.biz.user.model.relation.req.InteractionAddReq;
import com.newzkl.platform.base.biz.user.model.relation.res.InteractionCountRes;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserInteractionDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户互动领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service("userInteractionDomainImpl")
@RequiredArgsConstructor
public class UserInteractionDomainImpl implements UserInteractionDomain {

    private final UserInteractionRepository userInteractionRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean add(InteractionAddReq addVO) {
        InteractionQuery existsQuery = TransferUtils.transfer(addVO, InteractionQuery.class,(s,d)->{
            d.setTargetId(s.getTargetId());
            d.setUserId(s.getUserId());
        });
        if (userInteractionRepository.exists(existsQuery)) {
            log.info("用户{}已对目标{}执行过{}", addVO.getUserId(), addVO.getTargetId(), addVO.getTargetType());
            return true;
        }

        return userInteractionRepository.add(TransferUtils.transfer(addVO, UserInteractionDTO.class));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancel(InteractionAddReq addVO) {
        InteractionQuery cancelQuery = TransferUtils.transfer(addVO, InteractionQuery.class,(s,d)->{
            d.setTargetId(s.getTargetId());
            d.setUserId(s.getUserId());
        });
        boolean result = userInteractionRepository.cancel(cancelQuery);
        ThrowsException.isFalse(result, BaseErrorCode.NODATA, addVO.getTargetType().getValue());

        return true;
    }

    @Override
    public Page<InteractionRPCRes> getUserInteractionsPage(InteractionQuery query) {
        return userInteractionRepository.queryByUserPage(query);
    }

    @Override
    public boolean checkIsInteracted(InteractionQuery query) {
        return userInteractionRepository.exists(query);
    }

    @Override
    public InteractionCountRes countTargetInteractions(TargetTypeEnum targetType, Long targetId, ActionTypeEnum actionType) {
        return userInteractionRepository.countByTarget(targetType, targetId, actionType);
    }

    @Override
    public List<InteractionCountRes> batchCountTargetInteractions(List<TargetTypeEnum> targetTypeList, List<Long> targetIdList) {
        return userInteractionRepository.batchCountByTarget(targetTypeList, targetIdList);
    }

    @Override
    public List<InteractionCountRes> batchCountTargetInteractions(TargetTypeEnum targetType, List<Long> targetIds, ActionTypeEnum actionType) {
        return userInteractionRepository.countByTargetList(targetType, targetIds, actionType);
    }

    @Override
    public List<BatchInteractionResult> batchCheckIsInteracted(BatchInteractionQuery batchQuery) {
        ThrowsException.isNull(batchQuery, BaseErrorCode.PARAM, "批量查询参数不能为空");
        ThrowsException.isTrue(batchQuery.getTargetType() == null, BaseErrorCode.PARAM, "targetType 不合法");
        ThrowsException.isTrue(batchQuery.getActionType() == null, BaseErrorCode.PARAM, "actionType 不合法");
        ThrowsException.isTrue(batchQuery.getItems() == null || batchQuery.getItems().isEmpty(), BaseErrorCode.PARAM, "批量检查的子项列表不能为空");
        return userInteractionRepository.batchExists(batchQuery);
    }
}
