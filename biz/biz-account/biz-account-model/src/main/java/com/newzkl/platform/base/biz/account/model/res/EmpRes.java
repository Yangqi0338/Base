package com.newzkl.platform.base.biz.account.model.res;

import com.newzkl.platform.base.biz.account.model.dto.EmpDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 员工聚合视图
 *
 * @author fang
 * @ext 主数据 emp / 副数据 account
 */
@Data
public class EmpRes extends EmpDTO {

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
     * 上级账号ID, 取 account.pid
     */
    private Long pid;
}
