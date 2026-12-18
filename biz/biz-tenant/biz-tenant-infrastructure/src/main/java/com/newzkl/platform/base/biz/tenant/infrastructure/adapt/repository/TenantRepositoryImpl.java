package com.newzkl.platform.base.biz.tenant.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.domain.adapt.repository.TenantRepository;
import com.newzkl.platform.base.biz.tenant.infrastructure.dao.TenantDAO;
import com.newzkl.platform.base.biz.tenant.infrastructure.entity.TenantDO;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 租户仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class TenantRepositoryImpl implements TenantRepository {

    private final TenantDAO tenantDAO;

    @Override
    public void save(TenantDTO tenant) {
        TenantDO tenantDO = TransferUtils.transfer(tenant, TenantDO.class);
        tenantDAO.insert(tenantDO);
        tenant.setId(tenantDO.getId());
    }

    @Override
    public int edit(TenantDTO tenant) {
        return tenantDAO.updateById(TransferUtils.transfer(tenant, TenantDO.class));
    }

    @Override
    public int deleteById(Long id) {
        return tenantDAO.deleteById(id);
    }

    @Override
    public TenantDTO getById(Long id) {
        return TransferUtils.transfer(tenantDAO.selectById(id), TenantDTO.class);
    }

    @Override
    public Page<TenantDTO> page(TenantQuery query) {
        Page<TenantDO> doPage = RepositorySupport.page(query);
        LambdaQueryWrapper<TenantDO> wrapper = new LambdaQueryWrapper<TenantDO>()
                .eq(TenantDO::getDelFlag, 0)
                .like(StrUtil.isNotBlank(query.getName()), TenantDO::getName, query.getName())
                .eq(StrUtil.isNotBlank(query.getCode()), TenantDO::getCode, query.getCode());
        tenantDAO.selectPage(doPage, wrapper);
        return TransferUtils.transferPage(doPage, TenantDTO.class);
    }

    @Override
    public TenantDTO getByChannelIdForUpdate(Long channelId) {
        return TransferUtils.transfer(tenantDAO.selectByChannelIdForUpdate(channelId), TenantDTO.class);
    }

    @Override
    public TenantDTO getByRequestDomain(String domain) {
        return TransferUtils.transfer(tenantDAO.selectByRequestDomain(domain), TenantDTO.class);
    }

    @Override
    public TenantDTO getByChannelId(Long channelId) {
        return TransferUtils.transfer(tenantDAO.selectByChannelId(channelId), TenantDTO.class);
    }

    @Override
    public Long getIdByCode(String code) {
        return tenantDAO.selectIdByCode(code);
    }
}
