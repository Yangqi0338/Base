package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 套餐类型查询
 */
@Data
public class VirtualPackageTypeRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐类型
     */
    private PackageEnum.Type packageType;
}
