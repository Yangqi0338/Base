package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 充值记录控制器
 *
 * <p>迁移自 new-scm {@code com.zkl.scm.finance.interfaces.pay.PaymentController}。
 * 旧实现直连 DAO + PageHelper 分页, 新实现改走 {@code PaymentDomain},
 * 分页由仓储层 {@code selectPage} 承担, action 不碰分页。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentDomain paymentDomain;

    /**
     * 充值记录查询
     *
     * @param query 查询入参
     * @return 支付记录分页
     */
    @PostMapping("/paymentList")
    @ApiPending
    public PlatformResult<Page<PaymentVO>> paymentList(@RequestBody PaymentQuery query) {
        if (AccountEnum.Identity.PLATFORM != SecurityUtils.getIdentity()) {
            query.setAccountId(SecurityUtils.getAccountId());
        }
        return PlatformResult.success(paymentDomain.tradeOrderQuery(query));
    }
}
