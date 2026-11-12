package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.virtual.repository.VirtualPackageRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.VirtualPackageDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.VirtualPackageDO;
import com.newzkl.platform.base.biz.goods.model.goods.entity.VirtualPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.VirtualPackageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PackageEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 通用套餐仓储实现
 */
@Repository
@RequiredArgsConstructor
public class VirtualPackageRepositoryImpl extends RepositorySupport implements VirtualPackageRepository {

    private final VirtualPackageDAO virtualPackageDAO;

    @Override
    public void create(VirtualPackageDTO packageDTO) {
        VirtualPackageDO entity = TransferUtils.transfer(packageDTO, VirtualPackageDO::new);
        virtualPackageDAO.insert(entity);
    }

    @Override
    public void update(VirtualPackageDTO packageDTO) {
        VirtualPackageDO entity = TransferUtils.transfer(packageDTO, VirtualPackageDO::new);
        virtualPackageDAO.updateById(entity);
    }

    @Override
    public VirtualPackageDTO detail(Long id) {
        VirtualPackageDO entity = virtualPackageDAO.selectById(id);
        return TransferUtils.transfer(entity, VirtualPackageDTO.class);
    }

    @Override
    public Page<VirtualPackageDTO> page(VirtualPackageQuery req) {
        Page<VirtualPackageDO> page = virtualPackageDAO.selectPage(RepositorySupport.page(req), virtualPackageDAO.getLw(req));
        return TransferUtils.transferPage(page, VirtualPackageDTO.class);
    }

    @Override
    public List<VirtualPackageDTO> list(VirtualPackageQuery req) {
        List<VirtualPackageDO> list = virtualPackageDAO.selectList(virtualPackageDAO.getLw(req));
        return TransferUtils.transfers(list, VirtualPackageDTO.class);
    }

    @Override
    public long countByTypeAndName(PackageEnum.Type packageType, String packageName, Long excludeId) {
        BaseLambdaQueryWrapper<VirtualPackageDO> wrapper = new BaseLambdaQueryWrapper<>(VirtualPackageDO.class);
        wrapper.eq(VirtualPackageDO::getPackageType, packageType);
        wrapper.eq(VirtualPackageDO::getPackageName, packageName);
        wrapper.ne(excludeId != null, VirtualPackageDO::getId, excludeId);
        return virtualPackageDAO.selectCount(wrapper);
    }
}
