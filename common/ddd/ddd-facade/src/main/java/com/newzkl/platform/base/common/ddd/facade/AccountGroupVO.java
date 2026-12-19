package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号分组基础信息
 *
 * @author sijiwang
 */
@Data
@Accessors(chain = true)
public class AccountGroupVO extends BaseRes {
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
     * 最近登录时间
     */
    private LocalDateTime lastLoginTime;
    /**
     * 帐号状态
     */
    private AccountEnum.State state;
    /**
     * 祖先链
     * @ext 格式 '0,根id,父id,' 尾带逗号, 不含自身, 最后一段=直接上级; 分佣追代取链尾段
     */
    private String pidList;
}
