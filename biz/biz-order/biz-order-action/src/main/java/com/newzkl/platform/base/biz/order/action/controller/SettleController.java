package com.newzkl.platform.base.biz.order.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.SettleRecordRes;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 交易-结算单
 *
 * <p>9402 重构后: 结算单按"供应商 × 归属日期"归档, 明细按结算类型×SPU 汇总;
 * settleTypeList 已按快照口径恢复, 数据源为 settle_order 行内 JSON 明细。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/sale/settle")
public class SettleController {

    @Autowired
    private SettleDomain settleDomain;

    /**
     * 结算单分页
     * @param settleRecordQuery
     * @return
     */
    @PostMapping("settleRecordPage")
    public PlatformResult<Page<SettleRecordRes>> settlePage(@RequestBody SettleRecordQuery settleRecordQuery) {
        if(AccountEnum.Identity.SUPPLIER == SecurityUtils.getIdentity()){
            settleRecordQuery.setSupplierId(SecurityUtils.getAccountId());
        }
        Page<SettleRecordRes> settleRecordVOPageInfo = settleDomain.settleRecordVOList(settleRecordQuery);
        return PlatformResult.success(settleRecordVOPageInfo);
    }
    /**
     * 结算单详情列表
     */
    @PostMapping("settleRecordItemPage")
    public PlatformResult<Page<SettleRecordItemVO>> settleRecordItemPage(@Validated @RequestBody SettleRecordItemQuery settleRecordItemQuery) {
        return PlatformResult.success(settleDomain.settleRecordItemPage(settleRecordItemQuery));
    }

    /**
     * 结算类型明细
     *
     * <p>货款 / 运费 / 售后扣款三类共用, 由 type 切换。数据源为 settle_order 行内 JSON 明细快照。</p>
     *
     * @param settleTypeListReq 结算单ID + 明细类型
     * @return 结算订单行列表; 越权时返回空列表
     */
    @PostMapping("settleTypeList")
    public PlatformResult<List<SettleOrderWaitVO>> settleTypeList(
            @Validated @RequestBody SettleTypeListReq settleTypeListReq) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();

        // 平台管理员/平台员工 (含未登录身份) 直接放行
        boolean platformIdentity = identity == null
                || AccountEnum.Identity.PLATFORM == identity || AccountEnum.Identity.EMP == identity;

        // 供应商仅可查归属自己的结算单; 其余身份一律按越权处理, 回空列表不报错
        if (!platformIdentity) {
            SettleRecordRes settleRecord = AccountEnum.Identity.SUPPLIER == identity
                    ? settleDomain.settleRecordVO(settleTypeListReq.getSettleRecordId()) : null;
            boolean ownRecord = settleRecord != null && SecurityUtils.getAccountId() != null
                    && SecurityUtils.getAccountId().equals(settleRecord.getSupplierId());
            if (!ownRecord) {
                return PlatformResult.success(Collections.emptyList());
            }
        }

        return PlatformResult.success(settleDomain.settleTypeList(settleTypeListReq));
    }

    /**
     * 结算单VO
     * @param idObj
     * @return
     */
    @PostMapping("settleRecordVO")
    public PlatformResult<SettleRecordRes> settleRecordVO(@RequestBody IdCommand idObj) {
        return PlatformResult.success(settleDomain.settleRecordVO(idObj.getId()));
    }
}
