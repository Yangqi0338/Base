package com.newzkl.platform.base.common.ddd.facade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 售后退款结果查询请求 (facade 自带 model, 防腐)
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SellAfterRefundQueryReq implements Serializable {

    /**
     * 三方退款单号
     */
    private String thirdTradeNo;
}
