package com.newzkl.platform.base.common.ddd.model.constant;


import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商品 SPU 错误码
 *
 * <p>号段 1100-1199</p>
 *
 * @author muc_fang
 * @Description:
 * @date 2023/8/1714:52
 */
@Getter
@AllArgsConstructor
public enum SpuErrorCode implements ErrorCode {

    BUY_START_QTY(1102, "起购数量不足"),
    EXISTS(1103, "商品已存在"),
    NOT_EXIST_OR_STATE_ERROR(1104, "商品不存在或无法修改状态"),
    AUDIT_STATE(1105, "商品审核状态不允许该操作"),
    GOODS_OFF_SHELF(1106, "该商品已下架，请刷新"),
    THIRD_PARTY_AUDIT_NOT_SUPPORTED(1107, "外部商品不支持审核"),
    THIRD_PARTY_REFRESH_UNAVAILABLE(1108, "未装配第三方商品刷新能力，无法上架"),
    THIRD_PARTY_DATA_UNAVAILABLE(1109, "未获取到第三方商品最新数据，无法上架"),
    THIRD_PARTY_GOODS_DELETED(1110, "第三方商品已删除，无法上架"),
    THIRD_PARTY_GOODS_OFF_SHELF(1111, "第三方商品已下架，无法上架"),
    NO_AVAILABLE_SKU(1112, "商品没有可售SKU，无法上架"),
    PURCHASE_PRICE_NOT_GREATER_THAN_SUPPLY(1113, "商品采购价必须大于供货价，无法上架"),
    /** 标签参数或时间区间不合法 */
    TAG_INVALID(1114, "商品标签参数或时间区间不合法"),
    /** 标签为读时派生，不允许持久化 */
    TAG_DERIVED(1115, "商品标签为读时派生，不允许持久化"),
    ;

    /**
     * 状态码
     */
    private final Integer code;
    /**
     * 状态码对应说明文案
     */
    private final String message;
}
