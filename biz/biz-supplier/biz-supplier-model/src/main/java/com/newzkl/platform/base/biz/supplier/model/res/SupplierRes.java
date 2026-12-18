package com.newzkl.platform.base.biz.supplier.model.res;

import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 供应商聚合视图
 *
 * <p>主数据 supplier / 副数据 account</p>
 *
 * @author fang
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SupplierRes extends SupplierDTO {

    /**
     * 登录名称（手机号）
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String head;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 邀请码
     */
    private String yqm;

    /**
     * 账号状态
     */
    private AccountEnum.State accountState;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginTime;

    /**
     * 上级甄选师 ID
     */
    private Long inviteAccountId;

    /**
     * 商品总数
     */
    private Integer goodsTotalCount;

    /**
     * 售卖中的商品
     */
    private Integer goodsOnSaleCount;

    /**
     * 待售卖的商品
     */
    private Integer goodsNotSaleCount;

    /**
     * 商品总金额
     */
    private Money goodsSaleAmount;

    /**
     * 商品月金额
     */
    private Money monthGoodsSaleAmount;

    /**
     * 商品总销量
     */
    private Integer goodsSaleCount;

    /**
     * 商品月销量
     */
    private Integer monthGoodsSaleCount;

    /**
     * 商品总成交销量
     */
    private Integer goodsDealCount;

    /**
     * 总订单笔数
     */
    private Integer totalOrderNumber;

    /**
     * 总售后笔数
     */
    private Integer totalRefundNumber;

    /**
     * 总售后金额
     */
    private Money totalRefundAmount;
}
