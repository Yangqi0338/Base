package com.newzkl.platform.base.biz.market.model.req.market;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 兑换码核销请求对象
 */
@Data
public class RedemptionCodeRedeemReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 券码
     */
    @NotBlank(message = "兑换码不能为空")
    @Size(max = 32, message = "兑换码长度不能超过32")
    private String code;
}
