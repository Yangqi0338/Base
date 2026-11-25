package com.newzkl.platform.base.biz.account.model.res;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 简易账号响应
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SimpleAccountRes extends BaseInfo {

    /**
     * 手机号
     */
    private String phone;

    /**
     * 昵称
     */
    private String nickname;
}
