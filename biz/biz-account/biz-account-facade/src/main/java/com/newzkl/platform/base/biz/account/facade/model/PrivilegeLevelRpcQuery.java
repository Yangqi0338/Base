package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按主键查询权益等级
 *
 * @author KC
 */
@Data
public class PrivilegeLevelRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 等级ID
     */
    private Long levelId;
}
