package com.newzkl.platform.base.biz.finance.model.purse.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 会员绑定银行卡入参
 *
 * <p>会员端添加银行卡, 卡号/银行名称/预留手机号落 account_tripartite_purse.commit_info</p>
 *
 * @author noah
 */
@Data
public class BankCardBindReq {

    /**
     * 银行卡号
     */
    @NotBlank(message = "银行卡号不能为空")
    private String cardNo;

    /**
     * 银行名称
     */
    @NotBlank(message = "银行名称不能为空")
    private String bankName;

    /**
     * 预留手机号
     */
    @NotBlank(message = "预留手机号不能为空")
    private String cardMobile;
}
