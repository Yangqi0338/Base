package com.newzkl.platform.base.biz.finance.action.controller;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.purse.service.BankService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankCardBindReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankCardDefaultReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.BankQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankBranchVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankCardVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.BankVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 银行信息控制器
 *
 * <p>提供银行详情查询、银行及支行分页列表查询能力, 以及会员端绑定银行卡能力。</p>
 *
 * @author kc
 */
@RestController
@RequestMapping("/bank")
@RequiredArgsConstructor
@Slf4j
public class BankController {

    private final BankService bankService;

    private final TripartitePurseDomain tripartitePurseDomain;

    /**
     * 银行详情
     *
     * @param id 银行主键
     * @return 银行详情
     * @deprecated [DEAD-ENDPOINT #128 审计 2026-07-24] 前端7仓零引用 + 后端无caller。
     *   待删: 若项目完成后仍未被接线调用, 则删除本方法。详见
     *   docs/planning/dead-endpoint-audit/README.md。
     */
    @ApiPending
    @GetMapping("/{id}")
    public PlatformResult<BankVO> detail(@PathVariable Long id) {
        return PlatformResult.success(bankService.detail(id));
    }

    /**
     * 查询银行分页列表
     *
     * @param query 查询条件
     * @return 银行分页
     */
    @PostMapping("/queryPageList")
    public PlatformResult<Page<BankVO>> queryPageList(@RequestBody BankQuery query) {
        return PlatformResult.success(bankService.queryPageList(query));
    }

    /**
     * 查询银行支行分页列表
     *
     * @param query 查询条件
     * @return 银行支行分页
     */
    @PostMapping("/queryBranchPageList")
    public PlatformResult<Page<BankBranchVO>> queryBranchPageList(@RequestBody BankQuery query) {
        return PlatformResult.success(bankService.queryBranchPageList(query));
    }

    /**
     * 查询银行列表
     *
     * @param query 查询条件
     * @return 银行列表
     */
    @PostMapping("/queryList")
    public PlatformResult<List<BankVO>> queryList(@RequestBody BankQuery query) {
        return PlatformResult.success(bankService.queryList(query));
    }

    /**
     * 查询银行支行列表
     *
     * @param query 查询条件
     * @return 银行支行列表
     */
    @PostMapping("/queryBranchList")
    public PlatformResult<List<BankBranchVO>> queryBranchList(@RequestBody BankQuery query) {
        return PlatformResult.success(bankService.queryBranchList(query));
    }

    /**
     * 绑定银行卡
     *
     * <p>会员端添加银行卡, 卡号/银行名称/预留手机号落 account_tripartite_purse.commit_info;
     * 纯落库, 无三方交互与短信校验</p>
     *
     * @param req 绑卡入参
     * @return 空结果
     */
    @RoleLimit(value = AccountEnum.Identity.MEMBER)
    @PostMapping("/bindBankCard")
    public PlatformResult<Void> bindBankCard(@RequestBody @Valid BankCardBindReq req) {
        tripartitePurseDomain.bindBankCard(req, SecurityUtils.getAccountId());
        return PlatformResult.success();
    }

    /**
     * 查询绑定银行卡列表
     *
     * <p>会员端查询本人已绑定的银行卡, 出参含默认卡标记</p>
     *
     * @return 绑定银行卡列表, 未绑卡返回空集合
     */
    @RoleLimit(value = AccountEnum.Identity.MEMBER)
    @GetMapping("/bankCardList")
    public PlatformResult<List<BankCardVO>> bankCardList() {
        return PlatformResult.success(tripartitePurseDomain.queryBankCardList(SecurityUtils.getAccountId()));
    }

    /**
     * 设置默认银行卡
     *
     * <p>会员端将本人已绑定的一张卡设为默认到账卡, 单默认语义: 先清旧默认标记再写新标记,
     * 卡号不存在或已解绑抛业务异常</p>
     *
     * @param req 设置默认卡入参
     * @return 空结果
     */
    @RoleLimit(value = AccountEnum.Identity.MEMBER)
    @PostMapping("/setDefaultBankCard")
    public PlatformResult<Void> setDefaultBankCard(@RequestBody @Valid BankCardDefaultReq req) {
        tripartitePurseDomain.setDefaultBankCard(req.getCardNo(), SecurityUtils.getAccountId());
        return PlatformResult.success();
    }
}
