package com.newzkl.platform.base.common.core.wechat.res;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * getuserphonenumber 响应
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PhoneResp extends WxBaseResp {

    /**
     * 手机号信息
     */
    private PhoneInfo phone_info;
}
