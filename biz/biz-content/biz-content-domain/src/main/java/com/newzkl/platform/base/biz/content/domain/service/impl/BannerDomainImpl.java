package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.BannerRepository;
import com.newzkl.platform.base.biz.content.domain.service.BannerDomain;
import com.newzkl.platform.base.biz.content.model.entity.BannerDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.BannerBizType;
import com.newzkl.platform.base.biz.content.model.query.BannerQuery;
import com.newzkl.platform.base.biz.content.model.req.BannerReq;
import com.newzkl.platform.base.biz.content.model.res.BannerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.properties.BannerProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 轮播图领域服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class BannerDomainImpl implements BannerDomain {

    private final BannerRepository bannerRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createBanner(BannerReq req) {
        BannerBizType bizType = req.getBizType();
        CommonEnum.YesOrNo isEnabled = req.getIsEnabled() == null ? CommonEnum.YesOrNo.NO : req.getIsEnabled();
        assertEnabledCount(bizType, null, isEnabled, BannerProperties.maxEnabledCount(bizType));

        BannerDTO banner = TransferUtils.transfer(req, BannerDTO::new);
        banner.setId(null);
        banner.setIsEnabled(isEnabled);
        banner.setSort(req.getSort() == null ? 0 : req.getSort());
        bannerRepository.save(banner);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBanner(BannerReq req) {
        BannerDTO existing = bannerRepository.getById(req.getId());
        ThrowsException.isNull(existing, BaseErrorCode.NODATA, "轮播图记录不存在");

        BannerBizType bizType = req.getBizType();
        CommonEnum.YesOrNo isEnabled = req.getIsEnabled() == null ? existing.getIsEnabled() : req.getIsEnabled();
        assertEnabledCount(bizType, req.getId(), isEnabled, BannerProperties.maxEnabledCount(bizType));

        BannerDTO banner = TransferUtils.transfer(req, BannerDTO::new);
        banner.setIsEnabled(isEnabled);
        banner.setSort(req.getSort() == null ? existing.getSort() : req.getSort());
        bannerRepository.update(banner);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBanner(Long id) {
        ThrowsException.isTrue(bannerRepository.getById(id) == null, BaseErrorCode.NODATA, "轮播图");
        bannerRepository.deleteById(id);
    }

    @Override
    public BannerRes getBanner(Long id) {
        BannerDTO banner = bannerRepository.getById(id);
        ThrowsException.isNull(banner, BaseErrorCode.NODATA, "轮播图记录不存在");
        return TransferUtils.transfer(banner, BannerRes.class);
    }

    @Override
    public Page<BannerRes> getBannerPage(BannerQuery query) {
        Page<BannerDTO> page = bannerRepository.page(query);
        return TransferUtils.transferPage(page, BannerRes.class);
    }

    @Override
    public List<BannerRes> listEnabled(BannerBizType bizType) {
        return TransferUtils.transfers(bannerRepository.listEnabled(bizType, BannerProperties.maxEnabledCount(bizType)), BannerRes.class);
    }

    /**
     * 校验启用数量是否超过上限
     *
     * @param bizType         业务类型
     * @param excludeId       需排除的主键
     * @param isEnabled       目标启用状态
     * @param maxEnabledCount 启用数量上限
     */
    private void assertEnabledCount(BannerBizType bizType, Long excludeId,
                                    CommonEnum.YesOrNo isEnabled, int maxEnabledCount) {
        if (!CommonEnum.YesOrNo.YES.equals(isEnabled)) {
            return;
        }
        int enabledCount = bannerRepository.countEnabled(bizType, excludeId);
        ThrowsException.isTrue(enabledCount >= maxEnabledCount, BaseErrorCode.EXECUTE, "业务类型[" + bizType.getValue() + "]启用轮播图数量已达上限 " + maxEnabledCount);
    }
}
