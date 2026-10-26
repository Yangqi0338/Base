package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;

/**
 * 视频计价规则
 *
 * <p>只负责分辨率到价格档位的映射; 视频按个计价, 单个任务产出一条视频, 定价即该档单价, 不随时长换算</p>
 */
public final class AiVideoPricingRule {

    private AiVideoPricingRule() {
    }

    /**
     * 解析分辨率价格档
     *
     * @param resolution 分辨率
     * @return 价格档位编码
     */
    public static AiEnum.MediaPriceCode code(String resolution) {
        ThrowsException.isTrue(resolution == null, BaseErrorCode.PARAM.getCode(), "视频分辨率尚未配置");
        return switch (resolution) {
            case "720" -> AiEnum.MediaPriceCode.VIDEO_720P;
            case "1080" -> AiEnum.MediaPriceCode.VIDEO_1080P;
            default -> throw new BusinessException(BaseErrorCode.PARAM.getCode(), "视频分辨率仅支持720和1080");
        };
    }
}
