package com.newzkl.platform.base.biz.content.model.res;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.content.model.vo.ProjectExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 项目详情视图对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ProjectRes extends BaseRes {

    /**
     * 名称
     */
    private String name;

    /**
     * 简介
     */
    private String desc;

    /**
     * 省编码
     */
    private Integer province;

    /**
     * 市编码
     */
    private Integer city;

    /**
     * 区编码
     */
    private Integer area;

    /**
     * 合作金额
     */
    private Money basicAmount;

    /**
     * 标签列表
     */
    private List<String> flags;

    /**
     * 详情
     */
    private String detail;

    /**
     * 当前账号是否已表示意向
     */
    private Boolean isInterest;

    /**
     * 意向人数
     */
    private Integer interestNum;

    /**
     * 视频列表 (按 index 升序)
     */
    private List<MaterialVideoInfo> videoList;

    /**
     * 封面视频 (index 最小的一条)
     */
    public MaterialVideoInfo getCoverVideo(){
        return CollUtil.getFirst(videoList);
    }

    /**
     * 项目扩展信息
     */
    @JsonUnwrapped
    private ProjectExpandVO expand;
}
