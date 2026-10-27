package com.newzkl.platform.base.biz.account.facade.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;

/**
 * @author muc_fang
 * @Description:
 
 */
@Data
@AllArgsConstructor
public class SupplierSaleCountAddDTO implements Serializable {
    private Long supplierId;
    private Integer addAmount;
    private Integer addCount;
}
