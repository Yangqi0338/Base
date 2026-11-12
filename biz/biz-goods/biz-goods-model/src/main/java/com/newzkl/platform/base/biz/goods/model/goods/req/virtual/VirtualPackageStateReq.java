package com.newzkl.platform.base.biz.goods.model.goods.req.virtual;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 通用套餐启停请求对象
 */
@Data
public class VirtualPackageStateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐ID
     */
    @NotNull(message = "套餐ID不能为空")
    private Long id;

    /**
     * 目标状态
     */
    @NotNull(message = "套餐状态不能为空")
    private CommonEnum.YesOrNo state;
}
