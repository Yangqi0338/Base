package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.biz.content.model.vo.ProjectExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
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
public class ProjectDTO extends BaseDTO {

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
     * 项目扩展信息
     */
    private ProjectExpandVO expand;
}
