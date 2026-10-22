package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.BrandDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.BrandDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandPageQuery;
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
    	BrandPageQuery query = new BrandPageQuery();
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
    public Integer brandCount(BrandPageQuery brandQuery) {
        return brandDAO.selectCount(brandDAO.getLw(brandQuery)).intValue();
    }

    @Override
    public Page<BrandDTO> brandPage(BrandPageQuery brandQuery) {
        Page<BrandDO> page = brandDAO.selectPage(RepositorySupport.page(brandQuery), brandDAO.getLw(brandQuery));
        return TransferUtils.transferPage(page, BrandDTO.class);
    }
}
