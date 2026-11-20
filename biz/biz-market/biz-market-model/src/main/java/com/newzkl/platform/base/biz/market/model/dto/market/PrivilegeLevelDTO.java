package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

/**
 * 权益等级信息
 *
 * @author KC
 */
@Data
public class PrivilegeLevelDTO {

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
