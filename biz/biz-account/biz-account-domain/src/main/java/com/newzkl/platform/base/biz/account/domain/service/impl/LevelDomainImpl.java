package com.newzkl.platform.base.biz.account.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.assembler.LevelAssembler;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 等级领域服务实现
 *
 * @author KC
 */
@Service("accountLevelDomainImpl")
@RequiredArgsConstructor
public class LevelDomainImpl implements LevelDomain {

    private final LevelRepository levelRepository;
    private final LevelAssembler assembler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(LevelReq req) {
        if (req.getId() == null) {
            checkDuplicate(req);
        } else {
            checkCombinationUnchanged(req);
        }

        LevelVO level = assembler.req2VO(req);
        if (req.getId() == null) {
            // 新增未指定启用状态与排序时给出可直接展示的默认值
            if (level.getEnable() == null) {
                level.setEnable(CommonEnum.YesOrNo.YES);
            }
            if (level.getSort() == null) {
                level.setSort(0);
            }
        }
        return levelRepository.save(level);
    }

    @Override
    public List<LevelRes> list(LevelQuery query) {
        return TransferUtils.transfers(levelRepository.list(query), assembler::vo2Res);
    }

    /**
     * 同一端、同一权益场景下级别不可重复
     *
     * @param req 等级入参
     */
    private void checkDuplicate(LevelReq req) {
        LevelQuery query = new LevelQuery();
        query.setType(req.getType());
        query.setPlanType(req.getPlanType());
        query.setValue(req.getValue());
        ThrowsException.isTrue(CollUtil.isNotEmpty(levelRepository.list(query)),
                BaseErrorCode.EXIST_DATA, "等级");
    }

    /**
     * 修改时端、权益场景与级别不可变更
     *
     * @param req 等级入参
     */
    private void checkCombinationUnchanged(LevelReq req) {
        LevelQuery query = new LevelQuery();
        query.setId(req.getId());
        LevelVO existing = CollUtil.getFirst(levelRepository.list(query));
        ThrowsException.isTrue(existing == null, BaseErrorCode.NODATA, "等级");
        ThrowsException.isTrue(existing.getType() != req.getType()
                        || existing.getPlanType() != req.getPlanType()
                        || !Objects.equals(existing.getValue(), req.getValue()),
                BaseErrorCode.PARAM, "等级端、权益场景和级别不可修改");
    }
}
