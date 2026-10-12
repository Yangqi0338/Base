package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单状态记录表
 * @author sijiwang
 */
@Data
public class OrderStateRecordEntity extends BaseDTO {

    /**
     * 交易单号（关联订单表）
     */
    private String orderNo;

    /**
     * 订单ID（关联订单表）
     */
    private Long orderId;

    /**
     * SKU订单ID（关联SKU订单表）
     */
    private Long skuOrderId;

    /**
     * 变更前订单状态
     */
    private OrderEnum.State beforeOrderState;

    /**
     * 变更后订单状态
     */
    private OrderEnum.State afterOrderState;

    /**
     * 下单人ID（关联用户表，匿名订单可为null）
     */
    private Long ordererId;

    /**
     * 操作人ID（关联用户表；系统自动操作时为null）
     */
    private Long operatorId;

    /**
     * 操作人角色
     */
    private AccountEnum.Identity operatorRoleId;

    /**
     * 角色描述（如：C端客户、系统、平台管理员）
     */
    private String roleDesc;

    /**
     * 操作时间（订单状态变更的实际时间）
     */
    private LocalDateTime operateTime;

    /**
     * 拓展信息：如操作备注、客户端类型、操作 IP 等
     */
    private String ext;
}
