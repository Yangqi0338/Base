package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PackagePurchaseRecordApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PrivilegeLevelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.VirtualPackageRepository;
import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.biz.market.model.query.market.VirtualPackageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageStateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.VirtualPackageRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierConfigVO;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 通用套餐领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VirtualPackageDomainImpl implements VirtualPackageDomain {

    private final VirtualPackageRepository virtualPackageRepository;

    private final DictApi dictApi;

    private final PrivilegeLevelApi privilegeLevelApi;

    private final PackagePurchaseRecordApi packagePurchaseRecordApi;

    @Override
    public void create(VirtualPackageCreateReq req) {
        validateConfig(req.getPackageType(), req.getBaseQuota(), req.getGiftQuota(), req.getPackagePrice(),
                req.getOriginalPrice(), req.getPurchaseLimit(), req.getLimitDimension(), req.getBaseValidityHours(),
                req.getGiftValidityHours());
        Long levelId = resolveLevelId(req.getPackageType(), req.getLevelId());
        validateLevel(req.getPackageType(), levelId, req.getSaleScope());
        ThrowsException.isTrue(
                virtualPackageRepository.countByTypeAndName(req.getPackageType(), req.getPackageName(), null) > 0,
                PackageErrorCode.PACKAGE_NAME_DUPLICATE);

        VirtualPackageDTO packageDTO = TransferUtils.transfer(req, VirtualPackageDTO::new);
        packageDTO.setLevelId(levelId);
        packageDTO.setSaleScope(distinctScope(req.getSaleScope()));
        // 新建套餐默认停用, 由平台显式上架
        packageDTO.setState(CommonEnum.YesOrNo.NO);
        virtualPackageRepository.create(packageDTO);
        log.info("[goods][virtual-package] 套餐新增完成 packageId={} code={}",
                packageDTO.getId(), packageDTO.getPackageCode());
    }

    @Override
    public void update(VirtualPackageUpdateReq req) {
        VirtualPackageDTO existing = get(req.getId());
        ThrowsException.isTrue(!existing.getPackageType().equals(req.getPackageType()),
                PackageErrorCode.PACKAGE_TYPE_IMMUTABLE);
        validateConfig(req.getPackageType(), req.getBaseQuota(), req.getGiftQuota(), req.getPackagePrice(),
                req.getOriginalPrice(), req.getPurchaseLimit(), req.getLimitDimension(), req.getBaseValidityHours(),
                req.getGiftValidityHours());
        Long levelId = resolveLevelId(req.getPackageType(), req.getLevelId());
        validateLevel(req.getPackageType(), levelId, req.getSaleScope());
        ThrowsException.isTrue(
                virtualPackageRepository.countByTypeAndName(req.getPackageType(), req.getPackageName(), req.getId()) > 0,
                PackageErrorCode.PACKAGE_NAME_DUPLICATE);

        VirtualPackageDTO packageDTO = TransferUtils.transfer(req, VirtualPackageDTO::new);
        packageDTO.setLevelId(levelId);
        packageDTO.setSaleScope(distinctScope(req.getSaleScope()));
        virtualPackageRepository.update(packageDTO);
        log.info("[goods][virtual-package] 套餐更新完成 packageId={} code={}", req.getId(), existing.getPackageCode());
    }

    @Override
    public void changeState(VirtualPackageStateReq req) {
        VirtualPackageDTO existing = get(req.getId());
        if (CommonEnum.YesOrNo.YES == req.getState()) {
            validateConfig(existing.getPackageType(), existing.getBaseQuota(), existing.getGiftQuota(),
                    existing.getPackagePrice(), existing.getOriginalPrice(), existing.getPurchaseLimit(),
                    existing.getLimitDimension(), existing.getBaseValidityHours(), existing.getGiftValidityHours());
            validateLevel(existing.getPackageType(), existing.getLevelId(), existing.getSaleScope());
        }
        VirtualPackageDTO packageDTO = new VirtualPackageDTO();
        packageDTO.setId(req.getId());
        packageDTO.setState(req.getState());
        virtualPackageRepository.update(packageDTO);
        log.info("[goods][virtual-package] 套餐状态变更完成 packageId={} state={}", req.getId(), req.getState());
    }

    @Override
    public Page<VirtualPackageRes> page(VirtualPackageQuery req) {
        return TransferUtils.transferPage(virtualPackageRepository.page(req), this::toRes);
    }

    @Override
    public VirtualPackageRes detail(Long id) {
        return toRes(get(id));
    }

    @Override
    public VirtualPackageDTO get(Long id) {
        VirtualPackageDTO packageDTO = virtualPackageRepository.detail(id);
        ThrowsException.isTrue(packageDTO == null, PackageErrorCode.PACKAGE_NOT_FOUND);
        return packageDTO;
    }

    @Override
    public List<Long> listPackageIds(PackageEnum.Type packageType) {
        VirtualPackageQuery query = new VirtualPackageQuery();
        query.setPackageType(packageType);
        return virtualPackageRepository.list(query).stream()
                .map(VirtualPackageDTO::getId)
                .toList();
    }

    @Override
    public Page<VirtualPackageRes> salePage(VirtualPackageQuery req) {
        Page<VirtualPackageRes> page = page(req);
        page.getRecords().forEach(res -> fillSeatPurchaseConfig(res, req.getIdentity()));
        fillSalePurchaseInfo(page.getRecords(), req.getAccountId(), req.getIdentity());
        return page;
    }

    @Override
    public VirtualPackageRes saleDetail(Long id, Long accountId, AccountEnum.Identity identity) {
        VirtualPackageDTO packageDTO = get(id);
        boolean onSale = CommonEnum.YesOrNo.YES == packageDTO.getState();
        boolean scopeAllowed = packageDTO.getSaleScope() != null && packageDTO.getSaleScope().contains(identity);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        VirtualPackageRes res = toRes(packageDTO);
        fillSeatPurchaseConfig(res, identity);
        res.setPurchasedCount(purchasedCount(accountId, identity, packageDTO));
        return res;
    }

    @Override
    public long purchasedCount(Long accountId, AccountEnum.Identity identity, VirtualPackageDTO packageDTO) {
        if (accountId == null || identity == null || packageDTO == null) {
            return 0L;
        }
        return resolvePurchasedCount(accountId, identity, packageDTO, new HashMap<>());
    }

    /**
     * 可售列表批量填充已购次数
     *
     * <p>按限购维度缓存统计结果, 同类型套餐只查询一次</p>
     *
     * @param records   可售套餐
     * @param accountId 当前账号ID
     * @param identity  当前身份
     */
    private void fillSalePurchaseInfo(List<VirtualPackageRes> records, Long accountId,
                                      AccountEnum.Identity identity) {
        if (records == null || records.isEmpty() || accountId == null || identity == null) {
            return;
        }
        Map<String, Long> cache = new HashMap<>();
        records.forEach(res -> res.setPurchasedCount(resolvePurchasedCount(accountId, identity, res, cache)));
    }

    /**
     * 解析套餐已购次数
     *
     * @param accountId  当前账号ID
     * @param identity   当前身份
     * @param packageDTO 套餐
     * @param cache      本次请求内的统计缓存
     * @return 已购次数
     */
    private long resolvePurchasedCount(Long accountId, AccountEnum.Identity identity, VirtualPackageDTO packageDTO,
                                       Map<String, Long> cache) {
        String cacheKey = limitCacheKey(packageDTO);
        return cache.computeIfAbsent(cacheKey, key -> {
            List<Long> packageIds = PackageEnum.LimitDimension.ACCOUNT_TYPE == packageDTO.getLimitDimension()
                    ? listPackageIds(packageDTO.getPackageType())
                    : List.of(packageDTO.getId());
            return packagePurchaseRecordApi.countPurchased(accountId, identity, packageIds);
        });
    }

    /**
     * 限购统计缓存键: 类型维度按套餐类型聚合, 其余按套餐聚合
     *
     * @param packageDTO 套餐
     * @return 缓存键
     */
    private String limitCacheKey(VirtualPackageDTO packageDTO) {
        return PackageEnum.LimitDimension.ACCOUNT_TYPE == packageDTO.getLimitDimension()
                ? "TYPE:" + packageDTO.getPackageType().getCode()
                : "PACKAGE:" + packageDTO.getId();
    }

    /**
     * 套餐数据转出参
     *
     * @param packageDTO 套餐数据
     * @return 套餐出参
     */
    private VirtualPackageRes toRes(VirtualPackageDTO packageDTO) {
        VirtualPackageRes res = TransferUtils.transfer(packageDTO, VirtualPackageRes::new);
        res.setPurchasedCount(0L);
        if (PackageEnum.Type.SERVICE == packageDTO.getPackageType()) {
            fillLevel(res, packageDTO.getLevelId());
            return res;
        }
        long baseQuota = packageDTO.getBaseQuota() == null ? 0L : packageDTO.getBaseQuota();
        long giftQuota = packageDTO.getGiftQuota() == null ? 0L : packageDTO.getGiftQuota();
        res.setTotalQuota(baseQuota + giftQuota);
        res.setQuotaUnit(packageDTO.getPackageType().getQuotaUnit());
        return res;
    }

    /**
     * 服务套餐填充等级名称与等级值
     *
     * @param res     套餐出参
     * @param levelId 关联等级ID
     */
    private void fillLevel(VirtualPackageRes res, Long levelId) {
        if (levelId == null) {
            return;
        }
        PrivilegeLevelDTO level = privilegeLevelApi.level(levelId);
        if (level == null) {
            return;
        }
        res.setLevelName(level.getName());
        res.setLevelValue(level.getValue());
    }

    /**
     * 校验套餐配置完整性
     *
     * @param packageType      套餐类型
     * @param baseQuota        基础额度
     * @param giftQuota        赠送额度
     * @param packagePrice     套餐现价
     * @param originalPrice    划线原价
     * @param purchaseLimit    限购数量
     * @param limitDimension   限购维度
     * @param baseValidityHours 基础有效期小时数
     * @param giftValidityHours 赠送有效期小时数
     */
    private void validateConfig(PackageEnum.Type packageType, Long baseQuota, Long giftQuota, Money packagePrice,
                                Money originalPrice, Integer purchaseLimit, PackageEnum.LimitDimension limitDimension,
                                Integer baseValidityHours, Integer giftValidityHours) {
        long base = baseQuota == null ? 0L : baseQuota;
        long gift = giftQuota == null ? 0L : giftQuota;
        if (PackageEnum.Type.SERVICE == packageType) {
            ThrowsException.isTrue(base != 0 || gift != 0, PackageErrorCode.PACKAGE_SERVICE_QUOTA_FORBIDDEN);
            ThrowsException.isTrue(baseValidityHours == null || baseValidityHours <= 0,
                    PackageErrorCode.PACKAGE_SERVICE_VALIDITY_REQUIRED);
        } else {
            ThrowsException.isTrue(base < 0 || gift < 0 || base + gift <= 0, PackageErrorCode.PACKAGE_QUOTA_INVALID);
        }
        ThrowsException.isTrue(purchaseLimit != null && limitDimension == null,
                PackageErrorCode.PACKAGE_LIMIT_DIMENSION_REQUIRED);

        long priceCent = packagePrice == null ? 0L : packagePrice.getCent();
        long originalCent = originalPrice == null ? 0L : originalPrice.getCent();
        ThrowsException.isTrue(originalCent > 0 && originalCent < priceCent, PackageErrorCode.PACKAGE_PRICE_INVALID);

        ThrowsException.isTrue(baseValidityHours != null && baseValidityHours <= 0, BaseErrorCode.PARAM,
                "基础额度有效期小时数必须大于0");
        ThrowsException.isTrue(giftValidityHours != null && giftValidityHours <= 0, BaseErrorCode.PARAM,
                "赠送额度有效期小时数必须大于0");
    }

    /**
     * 解析服务套餐等级, 新增未指定等级时默认取供应商企业服务一级
     *
     * @param packageType 套餐类型
     * @param levelId     请求指定等级ID
     * @return 实际使用的等级ID
     */
    private Long resolveLevelId(PackageEnum.Type packageType, Long levelId) {
        if (PackageEnum.Type.SERVICE != packageType || levelId != null) {
            return levelId;
        }
        PrivilegeLevelDTO defaultLevel = privilegeLevelApi
                .listLevels(AccountEnum.Client.SUPPLIER, PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)
                .stream()
                .filter(level -> Integer.valueOf(1).equals(level.getValue()))
                .findFirst()
                .orElse(null);
        ThrowsException.isTrue(defaultLevel == null, PackageErrorCode.PACKAGE_LEVEL_NOT_FOUND);
        return defaultLevel.getId();
    }

    /**
     * 校验套餐与权益等级的关联
     *
     * @param packageType 套餐类型
     * @param levelId     关联等级ID
     * @param saleScope   可售身份
     */
    private void validateLevel(PackageEnum.Type packageType, Long levelId, List<AccountEnum.Identity> saleScope) {
        if (PackageEnum.Type.SERVICE != packageType) {
            ThrowsException.isTrue(levelId != null, PackageErrorCode.PACKAGE_LEVEL_FORBIDDEN);
            return;
        }
        ThrowsException.isTrue(levelId == null, PackageErrorCode.PACKAGE_LEVEL_REQUIRED);
        PrivilegeLevelDTO level = privilegeLevelApi.level(levelId);
        ThrowsException.isTrue(level == null, PackageErrorCode.PACKAGE_LEVEL_NOT_FOUND);
        boolean scopeMatched = saleScope.stream()
                .filter(Objects::nonNull)
                .allMatch(identity -> identity.getClient() == level.getClient());
        ThrowsException.isTrue(!scopeMatched, PackageErrorCode.PACKAGE_LEVEL_SCOPE_MISMATCH);
    }

    /**
     * 席位套餐补充满减配置 (仅可售查询, 供应商取供应商配置, 其余身份取渠道配置)
     *
     * <p>非席位类型或身份为空时不填充, 对应字段保持 null</p>
     *
     * @param res      套餐出参
     * @param identity 当前身份
     */
    private void fillSeatPurchaseConfig(VirtualPackageRes res, AccountEnum.Identity identity) {
        if (PackageEnum.Type.SEAT != res.getPackageType() || identity == null) {
            return;
        }
        if (AccountEnum.Identity.SUPPLIER == identity) {
            String value = dictApi.get(DictEnum.Key.SUPPLIER_CONFIG.getCode());
            if (StrUtil.isBlank(value)) {
                return;
            }
            SupplierConfigVO config = JSONUtil.toBean(value, SupplierConfigVO.class);
            Integer skuSpaceFee = config.getSkuSpaceFee();
            res.setSeatOriginalPrice(skuSpaceFee == null ? null : Money.of(skuSpaceFee));
            res.setPurchaseMinimumNum(config.getPurchaseMinimumNum());
            return;
        }
        String value = dictApi.get(DictEnum.Key.CHANNEL_CONFIG.getCode());
        if (StrUtil.isBlank(value)) {
            return;
        }
        ChannelConfigVO config = JSONUtil.toBean(value, ChannelConfigVO.class);
        res.setSeatOriginalPrice(config.getSeatOriginalPrice());
        res.setPurchaseMinimumNum(config.getPurchaseMinimumNum());
    }

    /**
     * 可售身份去重 (过滤空元素, 避免逗号列 typeHandler 解析空值)
     */
    private List<AccountEnum.Identity> distinctScope(List<AccountEnum.Identity> saleScope) {
        return saleScope.stream().filter(Objects::nonNull).distinct().toList();
    }
}
