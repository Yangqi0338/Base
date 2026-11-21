package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 平台客服信息配置
 *
 * <p>以 JSON 串存于字典 {@code DictEnum.Key.CUSTOMER_SERVICE_CONFIG} (字典码 1014), 各字段均可选填,
 * 字典未配置时查询返回全空对象</p>
 *
 * @author KC
 */
@Data
public class CustomerServiceConfigVO implements Serializable {

    /**
     * 客服二维码图片地址
     */
    private String qrCodeUrl;

    /**
     * 客服手机号
     */
    private String mobilePhone;

    /**
     * 客服座机号
     */
    private String landlinePhone;

    /**
     * 客服说明
     */
    private String description;
}
