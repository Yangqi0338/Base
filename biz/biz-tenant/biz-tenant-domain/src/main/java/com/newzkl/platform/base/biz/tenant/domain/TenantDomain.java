package com.newzkl.platform.base.biz.tenant.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantInitFilesDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantCreateReq;
import com.newzkl.platform.base.biz.tenant.model.req.TenantQuery;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSaveReq;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierQuery;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantSupplierVO;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantVO;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * 租户领域服务
 *
 * @author KC
 */
public interface TenantDomain {

    /**
     * 创建租户
     *
     * @param req 创建入参
     * @return 新建租户 ID
     */
    Long create(TenantCreateReq req);

    /**
     * 更新租户信息
     *
     * @param req 更新入参 (id 必填)
     */
    void update(TenantSaveReq req);

    /**
     * 删除租户 (逻辑删除)
     *
     * @param id 租户 ID
     */
    void delete(Long id);

    /**
     * 查询租户详情
     *
     * @param id 租户 ID
     * @return 租户视图
     */
    TenantVO detail(Long id);

    /**
     * 分页查询租户
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<TenantVO> page(TenantQuery query);

    /**
     * 分页查询租户下供应商
     *
     * @param query 查询条件
     * @return 供应商分页
     */
    Page<TenantSupplierVO> supplierPage(TenantSupplierQuery query);

    /**
     * 充值采购金
     *
     * @param channelId 渠道账号 ID
     * @param amount    充值金额
     */
    void recharge(Long channelId, Money amount);

    /**
     * 扣减渠道采购金
     *
     * @param channelId 渠道账号 ID
     * @param amount    扣减金额 (分)
     * @param orderNo   渠道订单号
     */
    void deductChannelPurchase(Long channelId, Money amount, String orderNo);

    /**
     * 根据请求域名解析租户 ID
     *
     * @param domain 请求域名
     * @return 租户 ID，未匹配返回 null
     */
    Long resolveClientId(String domain);

    /**
     * 根据渠道账号 ID 查询租户 ID
     *
     * @param channelId 渠道账号 ID
     * @return 租户 ID，不存在返回 null
     */
    Long resolveTenantIdByChannelId(Long channelId);

    /**
     * 根据租户 ID 查询渠道账号 ID
     *
     * @param tenantId 租户 ID
     * @return 渠道账号 ID，不存在返回 null
     */
    Long resolveChannelIdByTenantId(Long tenantId);

    /**
     * 获取租户初始化文件
     *
     * @param id 租户 ID
     * @return 初始化 SQL 和分发配置
     */
    TenantInitFilesDTO getInitFiles(Long id);
}
