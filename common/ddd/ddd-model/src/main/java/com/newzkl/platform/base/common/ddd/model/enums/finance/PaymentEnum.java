package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;
import java.util.stream.Stream;

/**
 * 支付记录
 */
@Data
public class PaymentEnum implements Serializable {

    /**
     * 支付状态
     */
    @Getter
    @AllArgsConstructor
    public enum PayState implements IEnum<Integer> {
        PENDING(0,"待支付"),
        SUCCESS(1,"支付成功"),
        FAILED(2,"支付失败"),
        /** 超时关闭 */
        CLOSED(3,"已关闭"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static PayState getByType(Integer code) {
            return Stream.of(PayState.values())
                    .filter(extension -> extension.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 保证金支付类型
     */
    @Getter
    @AllArgsConstructor
    public enum PromisePayType {
        PENDING(0, "待支付"),
        SUCCESS(1, "支付成功"),
        FAILED(2, "支付失败"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static PayState getByType(Integer code) {
            return Stream.of(PayState.values())
                    .filter(extension -> extension.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    @Getter
    @AllArgsConstructor
    public enum PayType implements IEnum<Integer> {

        Direct(0, "直接"),
        WX(1, "微信"),
        ALIPAY(2, "支付宝"),
        PURCHASE(3, "采购金"),
        CDK(4, "兑换码"),
        /** 微信网页支付: PC 扫码下单, 与小程序 WX 区分 */
        WX_WEB(5, "微信网页支付"),
        /** 营销金: 供应商营销账户余额支付 */
        MARKETING(6, "运营账户"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static PayType getByCode(Integer code) {
            return Stream.of(PayType.values())
                    .filter(extension -> extension.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
