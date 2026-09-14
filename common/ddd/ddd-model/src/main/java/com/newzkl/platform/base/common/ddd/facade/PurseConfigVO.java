package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 对公账户配置 VO
 *
 * <p>本地化自旧 {@code com.zkl.scm.rpc.*} 对公转账配置, 以 JSON 串存于字典
 * {@code DictEnum.Key.PURSE}。</p>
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