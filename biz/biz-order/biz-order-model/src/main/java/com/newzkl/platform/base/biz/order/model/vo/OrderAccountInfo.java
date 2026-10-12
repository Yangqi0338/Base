package com.newzkl.platform.base.biz.order.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 订单会员信息
 * <p>
 * 出参以 @JsonUnwrapped(prefix = "member") 平铺为 memberName/memberImg/memberPhone;
 * 不加 id 字段, 避免平铺成 memberId 与 OrderVO 既有字段撞名
 */
@Data
public class OrderAccountInfo implements Serializable {

    /**
     * 昵称
     */
    private String name;

    /**
     * 头像
     */
    private String img;

    /**
     * 手机号
     */
    private String phone;
}
