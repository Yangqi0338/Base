package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.application.purse.service.TripartitePurseService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.EntUserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.UserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuEntUserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuUserApplyAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.EntUserApplyAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.UserApplyAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 汇付三方账户控制器
 *
 * @author niu
 */
@RestController
@RequestMapping("/huiFu")
@RequiredArgsConstructor
@FuncPermission("汇付三方账户")
public class HuiFuApiController {

    private final TripartitePurseService tripartitePurseService;
    private final TripartitePurseDomain tripartitePurseDomain;

    /**
     * 汇付企业开户
     *
     * @param request 企业开户申请
     * @return 开户结果
     */
    @FuncPermission("汇付企业开户")
    @PostMapping("/entOpenAccount")
    public PlatformResult<EntUserApplyAccountRes> entOpenAccount(@RequestBody @Valid HuiFuEntUserApplyAccountReq request) {
        return PlatformResult.success(tripartitePurseService.addEntAccountTripartitePurse(request));
    }

    /**
     * 用户汇付开户
     *
     * @param request 个人开户申请
     * @return 开户结果
     */
    @FuncPermission("用户汇付开户")
    @PostMapping("/userOpenAccount")
    public PlatformResult<UserApplyAccountRes> userOpenAccount(@RequestBody @Valid HuiFuUserApplyAccountReq request) {
        return PlatformResult.success(tripartitePurseService.addAccountTripartitePurse(request));
    }

    /**
     * 三方钱包信息
     * @return
     * @throws Exception
     */
    @GetMapping("/detail")
    public PlatformResult<AccountTripartitePurseVO> entCommitInfo() {
        AccountTripartitePurseVO tripartitePurseVO = tripartitePurseDomain.detail(SecurityUtils.getAccountId());
        return PlatformResult.success(tripartitePurseVO);
    }

    /**
     * 三方账户分页列表
     *
     * @param query 查询条件
     * @return 三方账户分页
     */
    @FuncPermission("三方账户分页查询")
    @PostMapping("/page")
    public PlatformResult<Page<AccountTripartitePurseVO>> page(@RequestBody @Valid AccountTripartitePurseQuery query) {
        return PlatformResult.success(tripartitePurseDomain.queryPage(query));
    }
}
