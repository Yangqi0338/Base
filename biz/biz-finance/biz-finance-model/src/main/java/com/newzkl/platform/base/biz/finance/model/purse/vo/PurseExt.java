package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 账户扩展

 */
@Data
public class PurseExt implements Serializable {

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 过期时间
     */
    private List<TermAmountVO> expireTimes;
}
