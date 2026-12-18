package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.BrandDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.BrandDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.BrandReq;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
* 品牌
* @author fang
*/
@Repository
@RequiredArgsConstructor
public class BrandRepositoryImpl extends RepositorySupport implements BrandRepository {

    private final BrandDAO brandDAO;

    @Override
    public void brandSave(BrandReq brand) {
    	brandDAO.insert(TransferUtils.transfer(brand, BrandDO::new));
    }

    @Override
    public void brandDelete(List<Long> idList) {
    	if (CollUtil.isEmpty(idList)) {
    		return;
    	}
    	BrandQuery query = new BrandQuery();
    	query.setIdList(idList);
    	brandDAO.delete(brandDAO.getLw(query));
    }

    @Override
    public void brandEdit(BrandReq brand) {
    	brandDAO.updateById(TransferUtils.transfer(brand, BrandDO::new));
    }

    @Override
    public BrandDTO brandById(Long id) {
    	return TransferUtils.transfer(brandDAO.selectById(id), BrandDTO.class);
    }

    @Override
    public Page<BrandDTO> brandPage(BrandQuery brandQuery) {
        Page<BrandDO> page = brandDAO.selectPage(RepositorySupport.page(brandQuery), brandDAO.getLw(brandQuery));
        return TransferUtils.transferPage(page, BrandDTO.class);
    }

    @Override
    public List<Long> listIdsByCreatorId(Long creatorId) {
        return brandDAO.selectList(Wrappers.<BrandDO>lambdaQuery().select(BrandDO::getId)
                        .eq(BrandDO::getCreatorId, creatorId).orderByAsc(BrandDO::getId))
                .stream().map(BrandDO::getId).toList();
    }

    @Override
    public boolean insert(BrandDTO brand) {
        return brandDAO.insert(TransferUtils.transfer(brand, BrandDO.class)) == 1;
    }

    @Override
    public boolean updateById(BrandDTO brand) {
        return brandDAO.updateById(TransferUtils.transfer(brand, BrandDO.class)) == 1;
    }
}
