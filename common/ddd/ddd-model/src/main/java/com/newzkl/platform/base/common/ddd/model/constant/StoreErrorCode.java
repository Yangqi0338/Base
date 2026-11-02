package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 店铺铺货错误码
 *
 * <p>号段 4200-4299</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum StoreErrorCode implements ErrorCode {

    STORE_NOT_PURCHASED(4200, "未购买门店，无法上架商品"),
    GOODS_PLATFORM_UNLISTED(4201, "商品已平台下架，无法上架"),
    GOODS_NOT_ON_SALE(4202, "商品未在售，无法上架"),
    PURCHASE_PRICE_INVALID(4203, "采购价缺失或无效，无法上架"),
    SELL_PRICE_BELOW_PURCHASE(4204, "销售价不能低于采购价"),
    SKU_NOT_AVAILABLE(4205, "SKU不可售，无法上架"),
    GOODS_NOT_EXIST_OR_NOT_UNLISTED(4206, "商品不存在或非下架状态"),
    GOODS_NOT_DELETABLE(4207, "部分商品不存在或不符合删除条件(未上架商品)"),
    GOODS_PLATFORM_UNLISTED_FOR_STORE(4208, "商品已平台下架，无法进行门店上下架操作"),
    GOODS_LISTED_OR_HAS_SALES(4209, "商品已上架或有销量，无法取消选品"),
    ;

    private final Integer code;
    private final String message;
}
