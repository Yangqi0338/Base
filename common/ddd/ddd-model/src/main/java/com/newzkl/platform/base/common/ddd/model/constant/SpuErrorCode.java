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
