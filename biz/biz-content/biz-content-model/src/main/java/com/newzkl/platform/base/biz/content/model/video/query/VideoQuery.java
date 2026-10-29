package com.newzkl.platform.base.biz.content.model.video.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;


import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.util.List;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 视频列表查询入参
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class VideoQuery extends QuerySupport implements Serializable {

    /**
     * 视频名称
     */
    private String name;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 是否显示
     *
     * @ext 0-不显示, 1-显示
     */
    private Integer isVisible;

    /**
     * 限制查询数量
     */
    private Integer limit;

    /**
     * 是否随机排序
     */
    private Boolean random;

    /**
     * 发布人ID
     */
    private Long issuerId;

    /**
     * id集合
     */
    private List<Long> idList;

    /**
     * 视频列表包含自己
     */
    private Boolean oneself;

    /**
     * 创建时间左
     * @ext 汇聚自原 getLwByPage, 仅仓储层构造时填入
     */
    @JsonIgnore
    private String createTimeL;

    /**
     * 创建时间右
     * @ext 汇聚自原 getLwByPage, 仅仓储层构造时填入
     */
    @JsonIgnore
    private String createTimeR;

    /**
     * 发布人ID集合
     * @ext 汇聚自原 getLwByPage/getLwByUserIssue, 仅仓储层构造时填入
     */
    @JsonIgnore
    private List<Long> issuerIds;

    /**
     * 当前登录账号 ID
     * @ext 仅在 oneself 为 false 时用于排除本人视频, 由仓储层填入
     */
    @JsonIgnore
    private Long accountId;
}
