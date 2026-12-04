package com.newzkl.platform.base.common.core.wechat.req;

/**
 * getwxacode 请求体（字段名匹配微信 JSON key）
 *
 * @param path         页面路径含 query
 * @param env_version  跳转版本: release / trial / develop
 * @param check_path   是否校验 page 已发布
 * @param width        码图宽度(px)
 * @author KC
 */
public record WxacodeReq(String path, String env_version, boolean check_path, Integer width) {
}
