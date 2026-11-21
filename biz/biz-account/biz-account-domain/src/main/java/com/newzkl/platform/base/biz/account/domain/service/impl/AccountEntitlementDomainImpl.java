package com.newzkl.platform.base.biz.account.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.domain.repository.AccountEntitlementRepository;
import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号权益领域服务实现
 *
 * @author KC
 */
@Service("accountEntitlementDomainImpl")
@RequiredArgsConstructor
public class AccountEntitlementDomainImpl implements AccountEntitlementDomain {

    private final AccountEntitlementRepository entitlementRepository;

    private final LevelRepository levelRepository;

    @Override
    @DistributedLock(key = "'entitlement:' + #req.accountId + ':' + #req.client + ':' + #req.planType")
    @Transactional(rollbackFor = Exception.class)
    public EntitlementVO activate(EntitlementActivateReq req) {
        validateActivateReq(req);
        LevelVO targetLevel = loadLevel(req.getLevelId());
        ThrowsException.isTrue(targetLevel.getType() != req.getClient()
                        || targetLevel.getPlanType() != req.getPlanType(),
                EntitlementErrorCode.ENTITLEMENT_LEVEL_MISMATCH);
        ThrowsException.isTrue(targetLevel.getEnable() != CommonEnum.YesOrNo.YES,
                EntitlementErrorCode.ENTITLEMENT_LEVEL_DISABLED);

        LocalDateTime now = LocalDateTime.now();
        EntitlementVO existing = entitlementRepository.detail(req.getAccountId(), req.getClient(), req.getPlanType());
        // 先保留原等级, 后续 target 会覆盖 levelId
        Long existingLevelId = existing == null ? null : existing.getLevelId();
        EntitlementVO target = existing == null ? new EntitlementVO() : existing;
        target.setAccountId(req.getAccountId());
        target.setClient(req.getClient());
        target.setPlanType(req.getPlanType());
        target.setEntitlementName(req.getEntitlementName());
        target.setLevelId(req.getLevelId());
        target.setPackageId(req.getPackageId());
        target.setOrderNo(req.getOrderNo());

        if (!isEffective(existing, now)) {
            target.setStartTime(now);
            target.setEndTime(now.plusHours(req.getValidityHours()));
        } else {
            LevelVO currentLevel = loadLevel(existingLevelId);
            int targetValue = targetLevel.getValue();
            int currentValue = currentLevel.getValue();
            if (targetValue == currentValue) {
                target.setStartTime(existing.getStartTime());
                target.setEndTime(existing.getEndTime().plusHours(req.getValidityHours()));
            } else {
                ThrowsException.exception(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED);
            }
        }
        target.setState(EntitlementEnum.State.ACTIVE);
        target.setId(entitlementRepository.save(target));
        return target;
    }

    @Override
    public EntitlementVO current(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType) {
        EntitlementVO entitlement = entitlementRepository.detail(accountId, client, planType);
        return isEffective(entitlement, LocalDateTime.now()) ? entitlement : null;
    }

    @Override
    public List<EntitlementVO> currentList(Long accountId, AccountEnum.Client client) {
        LocalDateTime now = LocalDateTime.now();
        return entitlementRepository.list(accountId, client).stream()
                .filter(entitlement -> isEffective(entitlement, now))
                .toList();
    }

    @Override
    public int expire() {
        return entitlementRepository.expire(LocalDateTime.now());
    }

    /**
     * 校验激活入参完整性
     *
     * @param req 激活入参
     */
    private void validateActivateReq(EntitlementActivateReq req) {
        ThrowsException.isTrue(req.getAccountId() == null || req.getClient() == null || req.getPlanType() == null
                        || StrUtil.isBlank(req.getEntitlementName()) || req.getLevelId() == null
                        || req.getPackageId() == null,
                EntitlementErrorCode.ENTITLEMENT_INVALID);
        ThrowsException.isTrue(req.getValidityHours() == null || req.getValidityHours() <= 0,
                EntitlementErrorCode.ENTITLEMENT_VALIDITY_INVALID);
    }

    /**
     * 加载并校验等级存在
     *
     * @param levelId 等级ID
     * @return 等级视图
     */
    private LevelVO loadLevel(Long levelId) {
        LevelQuery query = new LevelQuery();
        query.setId(levelId);
        LevelVO level = CollUtil.getFirst(levelRepository.list(query));
        ThrowsException.isTrue(level == null, EntitlementErrorCode.ENTITLEMENT_LEVEL_NOT_FOUND);
        return level;
    }

    /**
     * 权益是否生效
     *
     * @param entitlement 权益视图
     * @param now         当前时间
     * @return true=生效
     */
    private boolean isEffective(EntitlementVO entitlement, LocalDateTime now) {
        return entitlement != null && EntitlementEnum.State.ACTIVE == entitlement.getState()
                && entitlement.getEndTime() != null && entitlement.getEndTime().isAfter(now);
    }
}
