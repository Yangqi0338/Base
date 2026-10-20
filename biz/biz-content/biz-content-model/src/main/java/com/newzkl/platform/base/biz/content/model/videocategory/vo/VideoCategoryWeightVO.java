package com.newzkl.platform.base.biz.content.model.videocategory.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 视频分类权重
 *
 * @author KC
 */
@Data
@NoArgsConstructor
public class VideoCategoryWeightVO implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 权重值
     */
    private Integer weight;

    /**
     * 权重比例
     */
    private Integer weightRatio;

    /**
     * 构造视频分类权重
     *
     * @param id     主键ID
     * @param weight 权重值
     */
    public VideoCategoryWeightVO(Long id, Integer weight) {
        this.id = id;
        this.weight = weight;
    }
}
