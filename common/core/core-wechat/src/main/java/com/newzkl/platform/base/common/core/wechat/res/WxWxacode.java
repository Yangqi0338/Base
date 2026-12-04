package com.newzkl.platform.base.common.core.wechat.res;

import com.newzkl.platform.base.common.core.wechat.WxMethod;
import com.newzkl.platform.base.common.core.wechat.WxProperties;

/**
 * 小程序码生成入参
 *
 * <p>path 含落地页路径与 query；行为参数(envVersion/checkPath/width)未指定时回退
 * {@link WxProperties} 默认值。path 超过 128 字符由 {@link WxMethod#getWxacode(WxWxacode)}
 * 抛 PARAM。</p>
 *
 * @param path       页面路径含 query（如 pages/home/index?inviteCode=xx）
 * @param envVersion 跳转版本: release / trial / develop；null 回退配置默认
 * @param checkPath  是否校验 page 已发布；null 回退配置默认
 * @param width      码图宽度(px)；null 回退配置默认
 * @author KC
 */
public record WxWxacode(String path, String envVersion, Boolean checkPath, Integer width) {

    /**
     * 仅 path，其余参数回退配置默认
     *
     * @param path 页面路径含 query
     * @return 入参实体
     */
    public static WxWxacode of(String path) {
        return new WxWxacode(path, null, null, null);
    }
}
