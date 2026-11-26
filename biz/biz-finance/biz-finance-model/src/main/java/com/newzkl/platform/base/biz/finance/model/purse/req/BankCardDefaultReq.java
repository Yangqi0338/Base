package com.newzkl.platform.base.biz.finance.model.purse.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 会员设置默认银行卡入参
 *
 * <p>会员端将本人已绑定的一张卡设为默认到账卡, 单默认语义, 设新卡自动清旧标记</p>
 *
 * @author noah
 */
@Data
public class BankCardDefaultReq {

    /**
     * 银行卡号
     */
    @NotBlank(message = "银行卡号不能为空")
    private String cardNo;
}
