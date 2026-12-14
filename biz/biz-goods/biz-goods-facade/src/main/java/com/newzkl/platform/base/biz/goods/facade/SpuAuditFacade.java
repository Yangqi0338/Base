package com.newzkl.platform.base.biz.goods.facade;

import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditRefuseRpcReq;

/**
 * SPU 审核出站契约
 *
 * <p>由部署入口装配的具体实现决定审核语义：平台入口执行 P 侧审核，
 * SCM 入口执行 A 侧渠道审核。前端只调用统一审核入口。</p>
 *
 * @author KC
 */
public interface SpuAuditFacade {

    /**
     * 审核通过
     *
     * @param req 审核通过入参
     */
    void pass(SpuAuditPassRpcReq req);

    /**
     * 审核拒绝
     *
     * @param req 审核拒绝入参
     */
    void refuse(SpuAuditRefuseRpcReq req);
}
