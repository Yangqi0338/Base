package com.newzkl.platform.base.biz.finance.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 钱包按业务单号动账查询请求
 *
 * @author noah
 */
@Data
public class PurseBizNoRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业务单号
     * @ext 冻结/解冻流水 joinRecordKey, 如订单号
     */
    private String bizNo;

    /**
     * 构建查询请求
     *
     * @param bizNo 业务单号
     * @return 查询请求
     */
    public static PurseBizNoRpcQuery of(String bizNo) {
        PurseBizNoRpcQuery query = new PurseBizNoRpcQuery();
        query.setBizNo(bizNo);
        return query;
    }
}
