package com.newzkl.platform.base.biz.goods.domain.virtual.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.biz.goods.model.goods.entity.SeatPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.req.virtual.SeatPackageCreateReq;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.SeatPackageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.virtual.SeatPackageUpdateReq;
import com.newzkl.platform.base.biz.goods.model.goods.res.virtual.SeatPackageRes;
import com.newzkl.platform.base.biz.goods.domain.virtual.repository.SeatPackageRepository;
import com.newzkl.platform.base.biz.goods.domain.virtual.service.SeatPackageDomain;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 席位套餐
 */
@Service
@RequiredArgsConstructor
public class SeatPackageDomainImpl implements SeatPackageDomain {

    private final SeatPackageRepository seatPackageRepository;

    @Override
    public void create(SeatPackageCreateReq req) {
        SeatPackageDTO seatPackageDTO = TransferUtils.transfer(req, SeatPackageDTO::new);
        seatPackageRepository.create(seatPackageDTO);
        log.info("[goods][seat-package] 席位套餐新增完成 seatPackageId={} code={}",
                seatPackageDTO.getId(), seatPackageDTO.getSeatPackageCode());
    }

    @Override
    public void update(SeatPackageUpdateReq req) {
        SeatPackageDTO seatPackageDTO = TransferUtils.transfer(req, SeatPackageDTO::new);
        seatPackageRepository.update(seatPackageDTO);
        log.info("[goods][seat-package] 席位套餐更新完成 seatPackageId={} code={}",
                seatPackageDTO.getId(), seatPackageDTO.getSeatPackageCode());
    }

    @Override
    public Page<SeatPackageRes> seatPackagePage(SeatPackageQuery req) {
        return TransferUtils.transferPage(seatPackageRepository.seatPackagePage(req), SeatPackageRes.class);
    }

    @Override
    public SeatPackageRes detail(Long id) {
        SeatPackageDTO res = seatPackageRepository.detail(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "席位套餐记录不存在");
        return TransferUtils.transfer(res, SeatPackageRes.class);
    }
}
