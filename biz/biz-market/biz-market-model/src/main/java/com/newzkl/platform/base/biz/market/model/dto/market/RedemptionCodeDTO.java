package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 兑换码券码领域对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RedemptionCodeDTO extends BaseDTO {

    /**
     * 批次ID
     */
    private Long batchId;

    /**
     * 券码
     * @ext 16 位大写字母与数字组合, 生成时匿名
     */
    private String code;

    /**
     * 券码状态
     */
    private RedemptionCodeEnum.CodeState state;

    /**
     * 使用账号ID
     * @ext 核销成功时写入
     */
    private Long usedAccountId;

    /**
     * 使用手机号
     * @ext 核销成功时写入
     */
    private String usedPhone;

    /**
     * 使用时间
     * @ext 核销成功时写入
     */
    private LocalDateTime usedTime;
}
