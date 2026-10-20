package com.newzkl.platform.base.biz.content.model.videocategory.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.content.model.enums.RecommendGroupEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 视频分类分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class VideoCategoryPageQuery extends PageQuery implements Serializable {

    /**
     * 分类名称(模糊匹配)
     */
    private String name;

    /**
     * 分类主键
     * @ext 汇聚自原 getLwById, 为空时不追加条件
     */
    private Long id;

    /**
     * 分类主键集合
     * @ext 汇聚自原 getLwByIdList, 为空时不追加条件
     */
    private List<Long> idList;

    /**
     * 推荐人群名称集合
     * @ext 汇聚自原 getLwByRecommendGroups, 为空时不追加条件
     */
    private List<RecommendGroupEnum> recommendGroups;

    /**
     * 是否启用(0-禁用, 1-启用)
     * @ext 汇聚自原 getLwByRecommendGroups/getLwByEnabled 的固定启用条件, 为空时不追加条件
     */
    private Integer isEnabled;

    /**
     * 是否按排序值升序、创建时间倒序
     * @ext 仅分页与推荐人群查询置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderBySortAndCreateTime;
}
