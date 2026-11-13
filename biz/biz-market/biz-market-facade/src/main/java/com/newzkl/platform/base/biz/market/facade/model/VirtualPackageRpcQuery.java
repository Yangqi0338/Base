package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 套餐主键查询
 */
@Data
public class VirtualPackageRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐主键
     */
    private Long packageId;
}
