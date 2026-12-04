package com.newzkl.platform.base.common.core.wechat.res;

import lombok.Data;

/**
 * phone_info 嵌套对象（微信字段名为 purePhoneNumber，camelCase）
 *
 * @author KC
 */
@Data
public class PhoneInfo {

    /**
     * 纯手机号（不含区号）
     */
    private String purePhoneNumber;
}
