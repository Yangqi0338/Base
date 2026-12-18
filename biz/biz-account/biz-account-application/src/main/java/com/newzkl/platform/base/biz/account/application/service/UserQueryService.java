package com.newzkl.platform.base.biz.account.application.service;

import com.newzkl.platform.base.biz.account.model.vo.MemberVO;

/**
 * @author muc_fang
 * @Description: 会员查询服务(saas/1.0 移植版, 仅保留数字底座存证所需 memberVO; 1.0 全量版的 supplier 系方法依赖的 SupplierClientDomain saas 已移除)
 */
public interface UserQueryService {

    /**
     * member详情
     *
     * @param memberId
     * @return
     */
    MemberVO memberVO(Long memberId);
}
