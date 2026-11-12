package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

import java.util.List;

/**
 * 账户扩展

 */
@Data
public class PurseExt {

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 过期时间
     */
    private List<TermAmountVO> expireTimes;
}
