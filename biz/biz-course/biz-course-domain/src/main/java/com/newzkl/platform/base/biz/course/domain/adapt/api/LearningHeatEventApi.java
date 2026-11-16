package com.newzkl.platform.base.biz.course.domain.adapt.api;

/**
 * 学习内容热度事件出站端口
 *
 * <p>埋点事件经 MQ 投递, 消费端做 UV 去重与热度计分</p>
 *
 * @author noah
 */
public interface LearningHeatEventApi {

    /**
     * 投递学习内容访问埋点事件
     *
     * @param courseId  内容主键
     * @param accountId 访问人账号ID
     */
    void publishContentVisit(Long courseId, Long accountId);
}
