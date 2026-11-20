package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.VirtualPackageRepository;
import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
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
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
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

    @Override
    public void create(VirtualPackageCreateReq req) {
        validateConfig(req.getBaseQuota(), req.getGiftQuota(), req.getPackagePrice(), req.getOriginalPrice(),
                req.getPurchaseLimit(), req.getLimitDimension(), req.getBaseValidityHours(),
                req.getGiftValidityHours());
        ThrowsException.isTrue(
                virtualPackageRepository.countByTypeAndName(req.getPackageType(), req.getPackageName(), null) > 0,
                PackageErrorCode.PACKAGE_NAME_DUPLICATE);

        VirtualPackageDTO packageDTO = TransferUtils.transfer(req, VirtualPackageDTO::new);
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
        validateConfig(req.getBaseQuota(), req.getGiftQuota(), req.getPackagePrice(), req.getOriginalPrice(),
                req.getPurchaseLimit(), req.getLimitDimension(), req.getBaseValidityHours(),
                req.getGiftValidityHours());
        ThrowsException.isTrue(
                virtualPackageRepository.countByTypeAndName(req.getPackageType(), req.getPackageName(), req.getId()) > 0,
                PackageErrorCode.PACKAGE_NAME_DUPLICATE);

        VirtualPackageDTO packageDTO = TransferUtils.transfer(req, VirtualPackageDTO::new);
        packageDTO.setSaleScope(distinctScope(req.getSaleScope()));
        virtualPackageRepository.update(packageDTO);
        log.info("[goods][virtual-package] 套餐更新完成 packageId={} code={}", req.getId(), existing.getPackageCode());
    }

    @Override
    public void changeState(VirtualPackageStateReq req) {
        VirtualPackageDTO existing = get(req.getId());
        if (CommonEnum.YesOrNo.YES == req.getState()) {
            validateConfig(existing.getBaseQuota(), existing.getGiftQuota(), existing.getPackagePrice(),
                    existing.getOriginalPrice(), existing.getPurchaseLimit(), existing.getLimitDimension(),
                    existing.getBaseValidityHours(), existing.getGiftValidityHours());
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
        return page;
    }

    @Override
    public VirtualPackageRes saleDetail(Long id, AccountEnum.Identity identity) {
        VirtualPackageDTO packageDTO = get(id);
        boolean onSale = CommonEnum.YesOrNo.YES == packageDTO.getState();
        boolean scopeAllowed = packageDTO.getSaleScope() != null && packageDTO.getSaleScope().contains(identity);
        ThrowsException.isFalse(onSale && scopeAllowed, PackageErrorCode.PACKAGE_NOT_SALE);
        VirtualPackageRes res = toRes(packageDTO);
        fillSeatPurchaseConfig(res, identity);
        return res;
    }

    @Override
    public long purchasedCount(Long accountId, VirtualPackageDTO packageDTO) {
        // 已购次数由财务域按动账流水统计; 本查询端口暂不回填
        return 0L;
    }

    /**
     * 套餐数据转出参
     *
     * @param packageDTO 套餐数据
     * @return 套餐出参
     */
    private VirtualPackageRes toRes(VirtualPackageDTO packageDTO) {
        VirtualPackageRes res = TransferUtils.transfer(packageDTO, VirtualPackageRes::new);
        long baseQuota = packageDTO.getBaseQuota() == null ? 0L : packageDTO.getBaseQuota();
        long giftQuota = packageDTO.getGiftQuota() == null ? 0L : packageDTO.getGiftQuota();
        res.setTotalQuota(baseQuota + giftQuota);
        res.setQuotaUnit(packageDTO.getPackageType().getQuotaUnit());
        res.setPurchasedCount(0L);
        return res;
    }

    /**
     * 校验套餐配置完整性
     */
    private void validateConfig(Long baseQuota, Long giftQuota, Money packagePrice, Money originalPrice,
                                Integer purchaseLimit, PackageEnum.LimitDimension limitDimension,
                                Integer baseValidityHours, Integer giftValidityHours) {
        long base = baseQuota == null ? 0L : baseQuota;
        long gift = giftQuota == null ? 0L : giftQuota;
        ThrowsException.isTrue(base < 0 || gift < 0 || base + gift <= 0, PackageErrorCode.PACKAGE_QUOTA_INVALID);

        long priceCent = packagePrice == null ? 0L : packagePrice.getCent();
        long originalCent = originalPrice == null ? 0L : originalPrice.getCent();
        ThrowsException.isTrue(originalCent > 0 && originalCent < priceCent, PackageErrorCode.PACKAGE_PRICE_INVALID);

        ThrowsException.isTrue(purchaseLimit != null && limitDimension == null,
                PackageErrorCode.PACKAGE_LIMIT_DIMENSION_REQUIRED);
        ThrowsException.isTrue(baseValidityHours != null && baseValidityHours <= 0, BaseErrorCode.PARAM,
                "基础额度有效期小时数必须大于0");
        ThrowsException.isTrue(giftValidityHours != null && giftValidityHours <= 0, BaseErrorCode.PARAM,
                "赠送额度有效期小时数必须大于0");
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
