package com.newzkl.platform.base.biz.user.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 目标对象互动汇总
 *
 * <p>按目标类型与目标ID聚合点赞/转发数量, 供内容域视频等列表装配互动数。</p>
 *
 * @author KC
 */
@Data
public class InteractionSummaryRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 目标类型编码
     */
    private String targetType;

    /**
     * 目标对象ID
     */
    private Long targetId;

    /**
     * 点赞数
     */
    private Integer likeCount;

    /**
     * 转发数
     */
    private Integer shareCount;
}
