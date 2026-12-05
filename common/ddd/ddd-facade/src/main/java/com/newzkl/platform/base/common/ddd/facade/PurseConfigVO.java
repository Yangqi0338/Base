package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 对公账户配置 VO
 *
 * @author KC
 */
@Data
public class PurseConfigVO implements Serializable {

    /**
     * 开户行号
     */
    private String bankOpenNumber;

    /**
     * 账户名称
     */
    private String bankAccountName;

    /**
     * 开户地址
     */
    private String bankOpenAddress;

    /**
     * 账户号码
     */
    private String bankAccountNumber;
}