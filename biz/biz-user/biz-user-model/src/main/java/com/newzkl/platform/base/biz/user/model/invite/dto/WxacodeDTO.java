package com.newzkl.platform.base.biz.user.model.invite.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 小程序码出站载体
 *
 * <p>domain {@code WxacodeApi} port 与 infrastructure 实现间的图片二进制载体</p>
 */
@Data
public class WxacodeDTO implements Serializable {

    /**
     * 码图二进制(jpeg)
     */
    private byte[] image;

    /**
     * 码指向的完整页面路径含 query(回带, 便于日志与联调)
     */
    private String path;
}
