package com.newzkl.platform.base.biz.tenant.domain.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantChannelApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantInitSqlApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantInitYamlApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantMarketApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantPurchaseApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantSupplierApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantSupplierStatApi;
import com.newzkl.platform.base.biz.tenant.domain.adapt.repository.TenantRepository;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantChannelDTO;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantInitFilesDTO;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantCreateReq;
import com.newzkl.platform.base.biz.tenant.model.req.TenantQuery;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSaveReq;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierQuery;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantExt;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantSupplierVO;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 租户领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantDomainImpl implements TenantDomain {

    private final TenantRepository tenantRepository;
    private final TenantPurchaseApi tenantPurchaseApi;
    private final TenantMarketApi tenantMarketApi;
    private final TenantInitSqlApi tenantInitSqlApi;
    private final ObjectProvider<TenantInitYamlApi> tenantInitYamlApiProvider;
    private final ObjectProvider<TenantChannelApi> tenantChannelApiProvider;
    private final ObjectProvider<TenantSupplierApi> tenantSupplierApiProvider;
    private final ObjectProvider<TenantSupplierStatApi> tenantSupplierStatApiProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    // 共用渠道开户的手机号锁，覆盖租户事务提交
    @DistributedLock(key = "'account:phone:' + #req.phone", waitTime = 10, leaseTime = 30)
    public Long create(TenantCreateReq req) {
        TenantChannelApi channelApi = tenantChannelApiProvider.getIfAvailable();
        ThrowsException.isTrue(channelApi == null, BaseErrorCode.NOT_SERVICE);

        TenantDTO tenant = TransferUtils.transfer(req, TenantDTO.class);
        tenant.setId(IdWorker.getId());

        TenantChannelDTO channel = channelApi.create(tenant.getId(), req.getPhone(), tenant.getName());
        TenantExt tenantExt = new TenantExt();
        tenantExt.setDeveloperId(channel.getDeveloperId());
        tenant.setChannelId(channel.getChannelId());
        tenant.setAppId(channel.getAppId());
        tenant.setAppSecret(channel.getAppSecret());
        tenant.setTenantExt(tenantExt);
        tenantRepository.save(tenant);
        tenantPurchaseApi.initChannelPurchase(tenant.getChannelId(), tenant.getName());

        // 创建租户时同步创建专属市场并绑定渠道
        tenantMarketApi.createExclusiveMarket(tenant.getId(),
                tenant.getName() + " 市场",
                "为 " + tenant.getName() + " 专属渠道市场",
                tenant.getChannelId());

        log.info("[TenantDomain] 租户 {} 创建成功", tenant.getId());
        return tenant.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(TenantSaveReq req) {
        TenantDTO tenant = requireExist(req.getId());
        BeanUtil.copyProperties(req, tenant, "id");
        tenantRepository.edit(tenant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireExist(id);
        tenantRepository.deleteById(id);
    }

    @Override
    public TenantVO detail(Long id) {
        TenantDTO tenant = requireExist(id);
        List<Long> channelIds = tenant.getChannelId() == null ? List.of() : List.of(tenant.getChannelId());
        Map<Long, Money> balances = channelIds.isEmpty() ? Map.of()
                : tenantPurchaseApi.queryChannelPurchaseBalances(channelIds);
        return toTenantVO(tenant, balances,
                querySupplierCounts(List.of(tenant.getId())),
                queryChannelStats(channelIds));
    }

    @Override
    public Page<TenantVO> page(TenantQuery query) {
        Page<TenantDTO> dtoPage = tenantRepository.page(query);
        List<Long> tenantIds = dtoPage.getRecords().stream()
                .map(TenantDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Long> channelIds = dtoPage.getRecords().stream()
                .map(TenantDTO::getChannelId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Money> balances = tenantPurchaseApi.queryChannelPurchaseBalances(channelIds);
        Map<Long, Long> supplierCounts = querySupplierCounts(tenantIds);
        Map<Long, TenantSupplierStatDTO> stats = queryChannelStats(channelIds);
        Page<TenantVO> voPage = new Page<>(dtoPage.getCurrent(), dtoPage.getSize(), dtoPage.getTotal());
        voPage.setRecords(dtoPage.getRecords().stream()
                .map(tenant -> toTenantVO(tenant, balances, supplierCounts, stats))
                .toList());
        return voPage;
    }

    @Override
    public Page<TenantSupplierVO> supplierPage(TenantSupplierQuery query) {
        TenantDTO tenant = requireExist(query.getTenantId());
        TenantSupplierApi supplierApi = tenantSupplierApiProvider.getIfAvailable();
        ThrowsException.isTrue(supplierApi == null, BaseErrorCode.NOT_SERVICE);
        Page<TenantSupplierVO> page = supplierApi.page(tenant.getId(), query);
        fillSupplierStats(tenant.getChannelId(), page.getRecords());
        return page;
    }

    @Override
    public void recharge(Long channelId, Money amount) {
        tenantPurchaseApi.rechargePurchase(channelId, amount);
        log.info("[TenantDomain] 渠道 {} 充值 {} 元", channelId, amount.getAmount());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductChannelPurchase(Long channelId, Money amount, String orderNo) {
        TenantDTO tenant = tenantRepository.getByChannelIdForUpdate(channelId);
        ThrowsException.isNull(tenant, BaseErrorCode.NO_AUTH, "渠道账号未关联有效租户");
        tenantPurchaseApi.initChannelPurchase(channelId, tenant.getName());
        tenantPurchaseApi.deductChannelPurchase(channelId, amount, orderNo);
    }

    @Override
    public Long resolveClientId(String domain) {
        if (StrUtil.isBlank(domain)) {
            return null;
        }
        TenantDTO tenant = tenantRepository.getByRequestDomain(domain);
        return tenant == null ? null : tenant.getId();
    }

    @Override
    public Long resolveTenantIdByChannelId(Long channelId) {
        if (channelId == null) {
            return null;
        }
        TenantDTO tenant = tenantRepository.getByChannelId(channelId);
        return tenant == null ? null : tenant.getId();
    }

    @Override
    public Long resolveChannelIdByTenantId(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        TenantDTO tenant = tenantRepository.getById(tenantId);
        return tenant == null ? null : tenant.getChannelId();
    }

    @Override
    public TenantInitFilesDTO getInitFiles(Long id) {
        TenantDTO tenant = requireExist(id);
        TenantInitYamlApi yamlApi = tenantInitYamlApiProvider.getIfAvailable();
        ThrowsException.isTrue(yamlApi == null, BaseErrorCode.NOT_SERVICE);
        String yaml = yamlApi.render(tenant.getAppId(), tenant.getAppSecret());
        String sql = tenantInitSqlApi.export(tenant);
        return new TenantInitFilesDTO(sql, yaml);
    }

    // ---- private ----

    private Map<Long, Long> querySupplierCounts(List<Long> tenantIds) {
        TenantSupplierApi supplierApi = tenantSupplierApiProvider.getIfAvailable();
        if (supplierApi == null || CollUtil.isEmpty(tenantIds)) {
            return Map.of();
        }
        return supplierApi.countByTenantIds(tenantIds);
    }

    private Map<Long, TenantSupplierStatDTO> queryChannelStats(List<Long> channelIds) {
        TenantSupplierStatApi statApi = tenantSupplierStatApiProvider.getIfAvailable();
        if (statApi == null || CollUtil.isEmpty(channelIds)) {
            return Map.of();
        }
        return statApi.summaryByChannelIds(channelIds);
    }

    private void fillSupplierStats(Long channelId, List<TenantSupplierVO> records) {
        if (channelId == null || CollUtil.isEmpty(records)) {
            return;
        }
        TenantSupplierStatApi statApi = tenantSupplierStatApiProvider.getIfAvailable();
        if (statApi == null) {
            return;
        }
        List<Long> supplierIds = records.stream()
                .map(TenantSupplierVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (supplierIds.isEmpty()) {
            return;
        }
        Map<Long, TenantSupplierStatDTO> stats = statApi.summaryBySupplierIds(channelId, supplierIds);
        for (TenantSupplierVO record : records) {
            TenantSupplierStatDTO stat = stats.get(record.getId());
            if (stat == null) {
                continue;
            }
            record.setGoodsCount(stat.getGoodsCount());
            record.setTradeAmount(stat.getTradeAmount());
        }
    }

    private TenantVO toTenantVO(TenantDTO tenant, Map<Long, Money> balances,
                                Map<Long, Long> supplierCounts,
                                Map<Long, TenantSupplierStatDTO> stats) {
        TenantVO vo = TransferUtils.transfer(tenant, TenantVO.class);
        vo.setGmtCreate(tenant.getCreateTime());
        vo.setChannelPurchaseBalance(tenant.getChannelId() == null ? Money.ZERO
                : balances.getOrDefault(tenant.getChannelId(), Money.ZERO));
        vo.setSupplierCount(supplierCounts.getOrDefault(tenant.getId(), 0L));
        TenantSupplierStatDTO stat = tenant.getChannelId() == null ? null : stats.get(tenant.getChannelId());
        vo.setGoodsCount(stat == null || stat.getGoodsCount() == null ? 0L : stat.getGoodsCount());
        vo.setTradeAmount(stat == null || stat.getTradeAmount() == null ? Money.ZERO : stat.getTradeAmount());
        return vo;
    }

    private TenantDTO requireExist(Long id) {
        TenantDTO tenant = tenantRepository.getById(id);
        ThrowsException.isTrue(tenant == null || (tenant.getDelFlag() != null && tenant.getDelFlag() == 1),
                AccountErrorCode.PARAM_ERROR, "租户不存在: {}", id);
        return tenant;
    }
}
