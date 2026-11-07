package com.newzkl.platform.base.biz.course.model.course.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 学习域状态切换统一入参
 *
 * <p>平台学习分类/发布人/内容的 updateStatus 用 {@code id}, 内容 batchShelf 用 {@code idList};
 * 不挂校验注解, 必填性由各端点自行校验。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseStatusReq extends BaseReq {

    /**
     * 主键, updateStatus 场景使用
     */
    private Long id;

    /**
     * 主键集合, batchShelf 场景使用
     */
    private List<Long> idList;

    /**
     * 目标状态
     *
     * @ext 1-启用/上架, 0-禁用/下架
     */
    private CommonEnum.YesOrNo isEnabled;
}
