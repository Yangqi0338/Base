package com.newzkl.platform.base.biz.user.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店基础信息
 *
 * <p>个人主页门店卡渲染所需字段</p>
 *
 * @author KC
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
     * 门店LOGO
     */
    private String logo;
}