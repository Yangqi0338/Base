package com.newzkl.platform.base.biz.finance.model.pay.res.huifu;

import com.newzkl.platform.base.biz.finance.model.support.TripartiteBaseRes;
import lombok.Data;

/**
 * @author niu
 * @description:
 * @date 2025-08-25 15:25:03
 */
@Data
public class HuiFuPayStateRes extends TripartiteBaseRes {

    /**
     * 交易状态 P：处理中；S：成功；F：失败；I：初始
     */
    private String transStat;

    /**
     * 账务状态 P：处理中；S：成功；F：失败；I：初始
     */
    private String acctStat;

}
