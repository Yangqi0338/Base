package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员绑定银行卡出参
 *
 * @author noah
 */
@Data
public class BankCardVO {

    /**
     * 银行卡号
     */
    private String cardNo;

    /**
     * 银行名称
     */
    private String bankName;

    /**
     * 预留手机号
     */
    private String cardMobile;

    /**
     * 是否默认卡
     */
    private Boolean isDefault;

    /**
     * 绑定时间
     */
    private LocalDateTime createTime;

}
