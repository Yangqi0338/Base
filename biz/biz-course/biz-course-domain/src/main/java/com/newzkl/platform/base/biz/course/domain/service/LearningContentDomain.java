package com.newzkl.platform.base.biz.course.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.util.List;

/**
 * 学习内容领域服务, 身份取当前登录人
 *
 * @author noah
 */
public interface LearningContentDomain {

    /**
     * 新增内容, 同时创建占位章节
     */
    LearningContentRes addContent(LearningContentReq req);

    /**
     * 编辑内容, 同步占位章节
     */
    LearningContentRes editContent(LearningContentReq req);

    /**
     * 按主键查内容
     */
    LearningContentRes getContentById(Long id);

    /**
     * 分页查内容
     */
    IPage<LearningContentRes> pageContent(LearningContentQuery query);

    /**
     * 删除内容, 上架中的内容不可删除
     */
    boolean deleteContent(Long id);

    /**
     * 批量上下架, 已是目标状态、不存在、上架不完整的内容跳过
     */
    void batchShelfContent(List<Long> idList, CommonEnum.YesOrNo isEnabled);

    /**
     * 渠道/供应商/消费者端分页查已上架且对应渠道可见的内容
     */
    IPage<LearningContentRes> visibleContentPage(LearningContentQuery query);

    /**
     * 渠道/供应商/消费者端按主键查已上架且对应渠道可见的内容
     */
    LearningContentRes visibleContentDetail(Long id);
}
