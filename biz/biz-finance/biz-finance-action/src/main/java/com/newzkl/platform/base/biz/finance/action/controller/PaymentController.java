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
            query.setIdentity(SecurityUtils.getIdentity());
        }
        return PlatformResult.success(paymentDomain.tradeOrderQuery(query));
    }
}
