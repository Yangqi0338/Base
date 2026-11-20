package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用套餐错误码
 *
 * <p>号段 2500-2599</p>
 */
@Getter
@AllArgsConstructor
public enum PackageErrorCode implements ErrorCode {

    PACKAGE_NOT_FOUND(2500, "套餐不存在"),
    PACKAGE_NOT_SALE(2501, "套餐不可售"),
    PACKAGE_NAME_DUPLICATE(2502, "同类型套餐名称已存在"),
    PACKAGE_QUOTA_INVALID(2503, "基础额度与赠送额度之和必须大于0"),
    PACKAGE_PRICE_INVALID(2504, "划线原价不能低于套餐现价"),
    PACKAGE_PURCHASE_LIMIT_EXCEEDED(2505, "已达到套餐限购数量"),
    PACKAGE_LIMIT_DIMENSION_REQUIRED(2506, "配置限购数量时必须指定限购维度"),
    PACKAGE_TYPE_IMMUTABLE(2507, "套餐类型与套餐编码创建后不可修改"),
    PACKAGE_SERVICE_QUOTA_FORBIDDEN(2508, "服务套餐不能配置额度"),
    PACKAGE_SERVICE_VALIDITY_REQUIRED(2509, "服务套餐必须配置大于0的基础有效期"),
    PACKAGE_SERVICE_LIMIT_FORBIDDEN(2510, "服务套餐不能配置限购"),
    PACKAGE_LEVEL_REQUIRED(2511, "服务套餐必须关联权益等级"),
    PACKAGE_LEVEL_NOT_FOUND(2512, "权益等级不存在"),
    PACKAGE_LEVEL_SCOPE_MISMATCH(2513, "可售对象与权益等级所属端不一致"),
    PACKAGE_LEVEL_FORBIDDEN(2514, "非服务套餐不能关联权益等级"),
    ;

    /**
     * 错误码
     */
    private final Integer code;

    /**
     * 错误文案
     */
    private final String message;
}
