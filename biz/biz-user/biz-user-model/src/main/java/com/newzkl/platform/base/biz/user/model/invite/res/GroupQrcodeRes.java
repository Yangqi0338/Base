package com.newzkl.platform.base.biz.user.model.invite.res;

import lombok.Data;

/**
 * 群分享小程序码出参
 *
 * <p>imageBase64 为裸 base64(无 {@code data:image/jpeg;base64,} 前缀), 前端自行加前缀后
 * 解码使用; path 为码指向的完整页面路径, 扫码落地页 onLoad 直接收到其中的 groupId 参数</p>
 */
@Data
public class GroupQrcodeRes {

    /**
     * 码图 base64
     */
    private String imageBase64;

    /**
     * 码指向的完整页面路径含 query
     */
    private String path;
}
