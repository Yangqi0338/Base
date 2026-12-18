package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 平台钱包账户汇总查询入参
 *
 * @author noah
 */
@Data
public class PurseSummaryQuery implements Serializable {

    /**
     * 钱包科目
     * @ext 平台端汇总仅支持余额(15)/CCI(14)两科目
     */
    @NotNull
    private PurseEnum.Type purseType;
}
