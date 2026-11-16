package com.newzkl.platform.base.biz.course.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 学习内容有效访问 UV 计分入参
 *
 * <p>调用方须按内容/账号/统计日唯一键去重后回调, 保证同一账号同内容同统计日仅回调一次</p>
 *
 * @author KC
 */
@Data
public class LearningVisitHeatRpcReq implements Serializable {

    /**
     * 学习内容主键
     */
    @NotNull
    private Long courseId;

    /**
     * 构造 UV 计分入参
     *
     * @param courseId 学习内容主键
     * @return UV 计分入参
     */
    public static LearningVisitHeatRpcReq of(Long courseId) {
        LearningVisitHeatRpcReq req = new LearningVisitHeatRpcReq();
        req.setCourseId(courseId);
        return req;
    }
}
