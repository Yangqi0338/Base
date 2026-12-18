package com.newzkl.platform.base.biz.tenant.model.dto;

/**
 * 分发初始化文件内容
 *
 * @param sql 初始化数据脚本
 * @param yaml 分发配置
 */
public record TenantInitFilesDTO(String sql, String yaml) {
}
