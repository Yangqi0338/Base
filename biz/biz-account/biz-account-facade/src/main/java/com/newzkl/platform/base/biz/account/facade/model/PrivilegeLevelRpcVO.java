package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 权益等级只读视图
 *
 * @author KC
 */
@Data
public class PrivilegeLevelRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 等级ID
     */
    private Long id;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 级别
     */
    private Integer value;

    /**
     * 等级名称
     */
    private String name;

    /**
     * 是否开启
     */
    private CommonEnum.YesOrNo enable;
}
