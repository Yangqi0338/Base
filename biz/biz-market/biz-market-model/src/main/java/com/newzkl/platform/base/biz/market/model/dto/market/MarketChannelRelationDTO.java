package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 
 * 市场绑定
 */
@Data
public class MarketChannelRelationDTO extends BaseDTO {
    /**
     * 市场id
     */
    private Long marketId;
    /**
     * 客户id
     */
    private Long userId;
    /**
     * 客户名称
     */
    private String userName;
    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;
    /**
     * 解除绑定时间
     */
    private LocalDateTime debindTime;
}