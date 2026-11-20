package com.newzkl.platform.base.biz.market.domain.market;

import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeRedeemDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeBatchCreateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeBatchRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeExportRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 兑换码领域服务
 */
public interface RedemptionCodeDomain {

    /**
     * 创建兑换码批次并生成匿名券码
     *
     * @param req 批次创建入参
     */
    void create(RedemptionCodeBatchCreateReq req);

    /**
     * 批次分页
     *
     * @param req 查询入参
     * @return 批次分页
     */
    Page<RedemptionCodeBatchRes> page(RedemptionCodeBatchQuery req);

    /**
     * 批次详情
     *
     * @param id 批次ID
     * @return 批次详情
     */
    RedemptionCodeBatchRes detail(Long id);

    /**
     * 提前结束批次
     *
     * @param id 批次ID
     */
    void end(Long id);

    /**
     * 作废批次
     *
     * @param id 批次ID
     */
    void cancel(Long id);

    /**
     * 批次下券码分页
     *
     * @param req 查询入参
     * @return 券码分页
     */
    Page<RedemptionCodeRes> pageCodes(RedemptionCodeQuery req);

    /**
     * 导出券码
     *
     * @param batchId 批次ID
     * @param state   券码状态, 为空时导出未使用券码
     * @return 导出数据, 无数据返回空集合
     */
    List<RedemptionCodeExportRes> export(Long batchId, RedemptionCodeEnum.CodeState state);

    /**
     * 核销券码
     *
     * @param code      券码
     * @param accountId 当前账号ID
     * @param phone     当前手机号
     * @param identity  当前身份
     * @return 核销结果, activate 标记是否需要应用层调用权益激活
     */
    RedemptionCodeRedeemDTO redeem(String code, Long accountId, String phone, AccountEnum.Identity identity);

    /**
     * 把截止时间已过的活动批次置为已结束
     *
     * @return 处理批次数
     */
    int expire();
}
