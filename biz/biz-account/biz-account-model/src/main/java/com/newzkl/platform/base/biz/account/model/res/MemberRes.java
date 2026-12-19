package com.newzkl.platform.base.biz.account.model.res;


import com.newzkl.platform.base.biz.account.model.dto.MemberDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员聚合视图
 *
 * @author fang
 * @ext 主数据 member / 副数据 account
 */
@Data
public class MemberRes extends MemberDTO {

    /**
     * 登录名称(手机号)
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
     * 账号状态 (DISABLE 禁用 / ENABLE 启用 / DESTROY 已注销)
     */
    private AccountEnum.State accountState;
    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginTime;
    /**
     * 邀请人账号ID, 取 account.invite_account_id
     */
    private Long inviteId;
    /**
     * 关联门店ID
     *
     * @ext 取默认门店, 无关联为空
     */
    private Long storeId;
    /**
     * 关联门店名称
     *
     * @ext 取默认门店, 无关联为空
     */
    private String storeName;

    /**
     * 统计：成交笔数
     */
    private Integer countDealNumber;
    /**
     * 统计：成交金额
     */
    private Money countDealAmount;
}
