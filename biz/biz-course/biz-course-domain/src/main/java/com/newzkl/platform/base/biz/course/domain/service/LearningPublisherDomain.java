package com.newzkl.platform.base.biz.course.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningPublisherQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningPublisherReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningPublisherRes;

import java.util.List;

/**
 * 学习发布人领域服务, 身份取当前登录人, 发布人即讲师
 *
 * @author noah
 */
public interface LearningPublisherDomain {

    /**
     * 新增发布人
     */
    LearningPublisherRes addPublisher(LearningPublisherReq req);

    /**
     * 编辑发布人
     */
    LearningPublisherRes editPublisher(LearningPublisherReq req);

    /**
     * 启用/禁用发布人
     *
     * @param id 发布人主键
     * @param enable 是否启用, true 启用 false 禁用
     * @return 是否成功
     */
    boolean changePublisherEnable(Long id, boolean enable);

    /**
     * 按主键查发布人
     */
    LearningPublisherRes getPublisherById(Long id);

    /**
     * 分页查发布人
     */
    IPage<LearningPublisherRes> pagePublisher(LearningPublisherQuery query);

    /**
     * 查全部启用发布人
     */
    List<LearningPublisherRes> listPublisherEnabled();

    /**
     * 删除发布人
     */
    boolean deletePublisher(Long id);
}
