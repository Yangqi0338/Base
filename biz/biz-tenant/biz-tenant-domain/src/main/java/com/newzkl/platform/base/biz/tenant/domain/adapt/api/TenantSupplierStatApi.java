package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;

import java.util.List;
import java.util.Map;

/**
 * 租户供应商统计出站端口
 *
 * <p>商品件数和成交额来自 BI 宽表，按渠道账号 ID 归属租户。</p>
 *
 * @author KC
 */
public interface TenantSupplierStatApi {

    /**
     * 查询渠道账号的供应商汇总指标
     *
     * @param channelId 渠道账号 ID
     * @return 汇总指标
     */
    TenantSupplierStatDTO summary(Long channelId);

    /**
     * 批量查询渠道账号的供应商汇总指标
     *
     * @param channelIds 渠道账号 ID 集合
     * @return 渠道账号 ID 到汇总指标的映射
     */
    Map<Long, TenantSupplierStatDTO> summaryByChannelIds(List<Long> channelIds);

    /**
     * 查询渠道账号下指定供应商的指标
     *
     * @param channelId   渠道账号 ID
     * @param supplierIds 供应商账号 ID 集合
     * @return 供应商账号 ID 到指标的映射
     */
    Map<Long, TenantSupplierStatDTO> summaryBySupplierIds(Long channelId, List<Long> supplierIds);
}
