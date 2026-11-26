package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 直邀账号分页 RPC 出参
 *
 * <p>total 即直邀总人数, 与列表同查询口径, 卡片汇总与明细共用</p>
 *
 * @author noah
 */
@Data
public class InviteePageRpcVO implements Serializable {

    /**
     * 直邀总人数
     */
    private Long total;

    /**
     * 明细列表
     */
    private List<InviteePageRpcItem> list;
}
