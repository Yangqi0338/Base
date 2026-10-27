package com.newzkl.platform.base.biz.finance.model.pay.req.huifu;

import lombok.Data;

/**
 * 汇付转出进度查询
 *
 * @author KC
 */
@Data
public class HuiFuRollOutQueryReq {

    /**
     * 收款方汇付ID (即转出时的 huifu_id)
     */
    private String huifuId;

    /**
     * 原交易请求日期 yyyyMMdd
     */
    private String orgReqDate;

    /**
     * 原交易请求流水号 (转出申请 id)
     */
    private String orgReqSeqId;

    /**
     * 原交易全局流水号 (已知时可用, 与请求流水号二选一)
     */
    private String orgHfSeqId;

}
