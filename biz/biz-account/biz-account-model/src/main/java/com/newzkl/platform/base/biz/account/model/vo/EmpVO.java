package com.newzkl.platform.base.biz.account.model.vo;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 员工身份视图
 *
 * <p>与 {@code emp} 表对齐。</p>
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class EmpVO extends BaseRes {

    /**
     * 岗位ID
     *
     * <p>历史遗留单值字段, 与列表字段并存, 查询以列表字段为准</p>
     */
    private Long jobId;

    /**
     * 员工类型
     */
    private AccountEnum.EmpType type;
}
