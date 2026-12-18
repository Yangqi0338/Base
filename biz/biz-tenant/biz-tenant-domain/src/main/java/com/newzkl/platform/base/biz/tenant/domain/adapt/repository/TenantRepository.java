package com.newzkl.platform.base.biz.tenant.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantQuery;

/**
 * 租户仓储
 *
 * <p>只收发 DTO，不暴露 DO。每个方法只命中一次持久化动作。</p>
 *
 * @author KC
 */
public interface TenantRepository {

    /**
     * 保存租户
     *
     * @param tenant 租户 DTO
     */
    void save(TenantDTO tenant);

    /**
     * 更新租户
     *
     * @param tenant 租户 DTO
     * @return 影响行数
     */
    int edit(TenantDTO tenant);

    /**
     * 按 ID 逻辑删除租户
     *
     * @param id 租户 ID
     * @return 影响行数
     */
    int deleteById(Long id);

    /**
     * 按 ID 查询租户
     *
     * @param id 租户 ID
     * @return 租户 DTO，找不到返回 null
     */
    TenantDTO getById(Long id);

    /**
     * 分页查询租户
     *
     * @param query 查询条件
     * @return 租户分页
     */
    Page<TenantDTO> page(TenantQuery query);

    /**
     * 按渠道账号 ID 查询租户并加行锁
     *
     * @param channelId 渠道账号 ID
     * @return 租户 DTO，找不到返回 null
     */
    TenantDTO getByChannelIdForUpdate(Long channelId);

    /**
     * 按请求域名查询租户
     *
     * @param domain 请求域名
     * @return 租户 DTO，找不到返回 null
     */
    TenantDTO getByRequestDomain(String domain);

    /**
     * 按渠道账号 ID 查询租户
     *
     * @param channelId 渠道账号 ID
     * @return 租户 DTO，找不到返回 null
     */
    TenantDTO getByChannelId(Long channelId);

    /**
     * 按租户编码查询租户 ID
     *
     * @param code 租户编码
     * @return 租户 ID，不存在返回 null
     */
    Long getIdByCode(String code);
}
