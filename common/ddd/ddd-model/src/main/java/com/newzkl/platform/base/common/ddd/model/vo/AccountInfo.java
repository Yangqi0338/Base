package com.newzkl.platform.base.common.ddd.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账户基础信息 (跨域 user AccountVO 降级为 finance 本地最小 DTO)
 *
 * @author KC
 */
@Data
public class AccountInfo implements Serializable {

    /**
     * 手机号
     */
    private String phone;

    /**
     * 头像
     */
    private String head;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 最近登录时间
     */
    private LocalDateTime lastLoginTime;
}
