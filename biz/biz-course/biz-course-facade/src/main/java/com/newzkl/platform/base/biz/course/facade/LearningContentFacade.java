package com.newzkl.platform.base.biz.course.facade;

import com.newzkl.platform.base.biz.course.facade.model.LearningVisitHeatRpcReq;

/**
 * 学习内容热度对外契约 (inbound provider)
 *
 * <p>入参收敛为 facade 自带 model {@link LearningVisitHeatRpcReq}。</p>
 *
 * @author KC
 */
public interface LearningContentFacade {

    /**
     * 有效访问 UV 计热度分
     *
     * <p>UV 去重由调用方按内容/账号/统计日唯一键保证, 同一账号同内容同统计日仅回调一次</p>
     *
     * @param req 有效访问 UV 计分入参(内容ID)
     */
    void incrVisitHeat(LearningVisitHeatRpcReq req);
}
