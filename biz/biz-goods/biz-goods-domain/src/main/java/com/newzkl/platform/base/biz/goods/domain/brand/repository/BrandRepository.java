package com.newzkl.platform.base.biz.goods.domain.brand.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.BrandReq;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;

import java.util.List;

/**
* 品牌
* @author fang
*/
public interface BrandRepository {

    void brandSave(BrandReq brandReq);

    void brandDelete(List<Long> idList);

    void brandEdit(BrandReq brandReq);

    BrandDTO brandById(Long id);

    Page<BrandDTO> brandPage(BrandQuery brandQuery);

    List<Long> listIdsByCreatorId(Long creatorId);

    boolean insert(BrandDTO brand);

    boolean updateById(BrandDTO brand);
}
