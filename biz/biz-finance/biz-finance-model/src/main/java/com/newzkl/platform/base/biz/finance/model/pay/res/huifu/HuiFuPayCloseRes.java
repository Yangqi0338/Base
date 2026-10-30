package com.newzkl.platform.base.biz.finance.model.pay.res.huifu;

import com.newzkl.platform.base.biz.finance.model.support.TripartiteBaseRes;
import lombok.Data;

/**
 * 汇付扫码交易关单结果
 *
 * @author KC
 */
@Data
public class HuiFuPayCloseRes extends TripartiteBaseRes {

    /**
     * 关单状态 P：处理中；S：成功；F：失败
     */
    private String transStat;

    /**
     * 原交易状态 P：处理中；S：成功；F：失败；I：初始
     */
    private String orgTransStat;
}
