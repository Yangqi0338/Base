package com.newzkl.platform.base.biz.course.application.provider;

import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.biz.course.facade.LearningContentFacade;
import com.newzkl.platform.base.biz.course.facade.model.LearningVisitHeatRpcReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 学习内容热度计分实现
 *
 * <p>承接有效访问 UV 事实做热度指数累加</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class LearningContentFacadeImpl implements LearningContentFacade {

    private final LearningContentDomain learningContentDomain;

    @Override
    public void incrVisitHeat(LearningVisitHeatRpcReq req) {
        learningContentDomain.incrVisitHeat(req.getCourseId());
    }
}
