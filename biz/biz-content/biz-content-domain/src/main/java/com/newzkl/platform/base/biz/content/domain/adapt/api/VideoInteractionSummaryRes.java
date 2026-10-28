package com.newzkl.platform.base.biz.content.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 视频互动汇总 (跨域 user InteractionFacade 降级为 content 本地 DTO)
 *
 * @author KC
 */
@Data
public class VideoInteractionSummaryRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 点赞数
     */
    private Integer likeNum;

    /**
     * 分享数
     */
    private Integer shareNum;
}
