package com.newzkl.platform.base.biz.course.domain.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.LecturerRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningPublisherDomain;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.req.LecturerReq;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 学习发布人领域服务实现, 身份取当前登录人
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class LearningPublisherDomainImpl implements LearningPublisherDomain {

    private final LecturerRepository lecturerRepository;

    @Override
    public LecturerRes addPublisher(LecturerReq req) {
        req.setIdentity(currentIdentity());
        return getPublisherById(lecturerRepository.save(req));
    }

    @Override
    public LecturerRes editPublisher(LecturerReq req) {
        getPublisherById(req.getId());
        req.setIdentity(currentIdentity());
        lecturerRepository.save(req);
        return getPublisherById(req.getId());
    }

    @Override
    public boolean changePublisherEnable(Long id, boolean enable) {
        getPublisherById(id);
        return lecturerRepository.updateEnabled(id, enable ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
    }

    @Override
    public LecturerRes getPublisherById(Long id) {
        LecturerRes res = lecturerRepository.detail(id, currentIdentity());
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "发布人记录不存在");
        return res;
    }

    @Override
    public IPage<LecturerRes> pagePublisher(LecturerQuery query) {
        query.setIdentity(currentIdentity());
        return lecturerRepository.pageList(query);
    }

    @Override
    public List<LecturerRes> listPublisherEnabled() {
        return lecturerRepository.listAllEnabled(currentIdentity());
    }

    @Override
    public boolean deletePublisher(Long id) {
        getPublisherById(id);
        return lecturerRepository.delete(List.of(id));
    }

    private AccountEnum.Identity currentIdentity() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        ThrowsException.isNull(identity, BaseErrorCode.NO_AUTH, "当前登录身份无效");
        return identity;
    }
}
