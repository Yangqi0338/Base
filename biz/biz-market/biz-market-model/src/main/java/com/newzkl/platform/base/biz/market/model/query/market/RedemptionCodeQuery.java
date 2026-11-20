package com.newzkl.platform.base.biz.market.model.query.market;

import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 兑换码券码分页查询
 */
@Data
public class RedemptionCodeQuery extends PageQuery {

    /**
     * 批次ID
     */
    @NotNull(message = "批次ID不能为空")
    private Long batchId;

    /**
     * 券码
     * @ext 精确匹配, 查询前统一转大写并去除首尾空格
     */
    private String code;

    /**
     * 使用手机号
     */
    private String phone;

    /**
     * 使用账号ID
     */
    private Long accountId;

    /**
     * 券码状态
     */
    private RedemptionCodeEnum.CodeState state;
}
