package com.newzkl.platform.base.biz.account.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店基础信息
 *
 * <p>账号 app 详情渠道商槽位渲染所需字段</p>
 *
 * @author guozr
 */
@Data
public class StoreBriefVO implements Serializable {

    /**
     * 门店ID
     */
    private Long id;

    /**
     * 门店名称
     */
    private String name;

    /**
     * 门店LOGO (作为数字门店地址 storeUrl 透传)
     */
    private String logo;
}
