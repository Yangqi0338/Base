package com.newzkl.platform.base.biz.market.model.dto.market;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商
 *
 * <p>跨域 account 契约 {@code ChannelOutVO} 在市场域的本地投影, 只保留市场-渠道关联关系
 * 需要的字段, 市场域不引用 other 域的 VO/DTO 类型。</p>
 *
 * @author KC
 */
@Data
public class ChannelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 渠道商账号ID
     */
    private Long id;

    /**
     * 渠道商名称
     */
    private String name;

    /**
     * 登录账号(手机号)
     */
    private String username;

    /**
     * 头像
     */
    private String headImg;

}
