package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;

/**
 * 视频请求时长计费规则
 */
public final class AiVideoPricingRule {
    private AiVideoPricingRule() { }
    /**
     * 解析分辨率价格档
     * @param resolution 分辨率
     * @return 每秒计费档
     */
    public static AiEnum.MediaPriceCode code(String resolution) {
        if (resolution == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频分辨率尚未配置");
        }
        return switch (resolution) {
            case "720" -> AiEnum.MediaPriceCode.VIDEO_720P;
            case "1080" -> AiEnum.MediaPriceCode.VIDEO_1080P;
            default -> throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频分辨率仅支持720和1080");
        };
    }
    /**
     * 合计请求费用
     * @param unitPrice 每秒单价
     * @param seconds 请求秒数
     * @return 预扣金额
     */
    public static Money total(Money unitPrice, int seconds) {
        if (seconds < 10 || seconds > 15 || Money.isNull(unitPrice) || unitPrice.smallerThan(Money.ZERO)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频时长或单价不合法");
        }
        return unitPrice.multiply(seconds);
    }
}
