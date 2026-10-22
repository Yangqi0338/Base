package com.newzkl.platform.base.biz.finance.model.account.req;

import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 渠道商服务费修改入参
 *
 * @author KC
 */
@Data
public class ServiceFeeConfigEdit {

    /**
     * 渠道商账号ID
     */
    @NotNull
    private Long accountId;

    /**
     * 服务费配置
     */
    @NotNull
    private ServiceFeeConfigVO serviceFeeConfigVO;

    /**
     * 选品范围
     */
    private ChannelEnum.PalletScope palletScope;
}
