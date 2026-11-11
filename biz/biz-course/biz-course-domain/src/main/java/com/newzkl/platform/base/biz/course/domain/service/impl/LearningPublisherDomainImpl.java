package com.newzkl.platform.base.biz.course.domain.service.impl;

import cn.hutool.core.bean.copier.CopyOptions;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.LecturerRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningPublisherDomain;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningPublisherQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningPublisherReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningPublisherRes;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.req.LecturerReq;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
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
 * <p>数据层复用讲师仓储, 入出参在本服务内与讲师模型互转</p>
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class LearningPublisherDomainImpl implements LearningPublisherDomain {

    private final LecturerRepository lecturerRepository;

    @Override
    public LearningPublisherRes addPublisher(LearningPublisherReq req) {
        LecturerReq lecturer = toLecturerReq(req);
        lecturer.setIdentity(currentIdentity());
        return getPublisherById(lecturerRepository.save(lecturer));
    }

    @Override
    public LearningPublisherRes editPublisher(LearningPublisherReq req) {
        getPublisherById(req.getId());
        LecturerReq lecturer = toLecturerReq(req);
        lecturer.setIdentity(currentIdentity());
        lecturerRepository.save(lecturer);
        return getPublisherById(req.getId());
    }

    @Override
    public boolean changePublisherEnable(Long id, boolean enable) {
        getPublisherById(id);
        return lecturerRepository.updateEnabled(id, enable ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
    }

    @Override
    public LearningPublisherRes getPublisherById(Long id) {
        LecturerRes res = lecturerRepository.detail(id, currentIdentity());
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "发布人记录不存在");
        return toPublisherRes(res);
    }

    @Override
    public IPage<LearningPublisherRes> pagePublisher(LearningPublisherQuery query) {
        LecturerQuery lecturerQuery = new LecturerQuery();
        lecturerQuery.reset(query);
        lecturerQuery.setLecturerName(query.getPublisherName());
        lecturerQuery.setIdentity(currentIdentity());
        return lecturerRepository.pageList(lecturerQuery).convert(this::toPublisherRes);
    }

    @Override
    public List<LearningPublisherRes> listPublisherEnabled() {
        return lecturerRepository.listAllEnabled(currentIdentity()).stream().map(this::toPublisherRes).toList();
    }

    @Override
    public boolean deletePublisher(Long id) {
        getPublisherById(id);
        return lecturerRepository.delete(List.of(id));
    }

    /**
     * 学习发布人入参转讲师入参
     *
     * <p>同名属性自动拷(id/avatarUrl), 发布人名称与讲师名称字段名不同需手动映射</p>
     *
     * @param req 学习发布人入参
     * @return 讲师入参
     */
    private LecturerReq toLecturerReq(LearningPublisherReq req) {
        return TransferUtils.transfer(req, LecturerReq::new,
                (s, d) -> d.setLecturerName(s.getPublisherName()), new CopyOptions().ignoreNullValue());
    }

    /**
     * 讲师出参转学习发布人出参
     *
     * <p>同名属性自动拷(id/createTime/updateTime/avatarUrl/isEnabled), 讲师名称与发布人名称字段名不同需手动映射</p>
     *
     * @param res 讲师出参
     * @return 学习发布人出参
     */
    private LearningPublisherRes toPublisherRes(LecturerRes res) {
        return TransferUtils.transfer(res, LearningPublisherRes::new,
                (s, d) -> d.setPublisherName(s.getLecturerName()), new CopyOptions().ignoreNullValue());
    }

    private AccountEnum.Identity currentIdentity() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        ThrowsException.isNull(identity, BaseErrorCode.NO_AUTH, "当前登录身份无效");
        return identity;
    }
}
