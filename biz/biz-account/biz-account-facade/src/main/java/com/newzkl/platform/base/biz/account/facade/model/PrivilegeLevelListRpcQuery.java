package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 按端与权益场景查询等级列表
 *
 * @author KC
 */
@Data
public class PrivilegeLevelListRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;
}
