package com.newzkl.platform.base.biz.goods.domain.brand.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.brand.service.BrandDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandPageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.BrandReq;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 品牌
 *
 * @author fang
 */
@Service
@RequiredArgsConstructor
public class BrandDomainImpl implements BrandDomain {

    private final BrandRepository brandRepository;

    @Override
    public Long brandSave(BrandReq brandReq) {
        if (brandReq.getId() == null) {
            brandRepository.brandSave(brandReq);
            log.info("[goods][brand] 品牌新增完成 brandId={} name={}", brandReq.getId(), brandReq.getName());
        } else {
            brandRepository.brandEdit(brandReq);
            log.info("[goods][brand] 品牌更新完成 brandId={} name={}", brandReq.getId(), brandReq.getName());
        }
        return brandReq.getId();
    }

    @Override
    public Integer brandCount(BrandPageQuery brandQuery) {
        return brandRepository.brandCount(brandQuery);
    }
    @Override
    public void brandDelete(List<Long> idList) {
        brandRepository.brandDelete(idList);
        log.info("[goods][brand] 品牌删除完成 count={}", idList == null ? 0 : idList.size());
    }

    @Override
    public BrandDTO brandById(Long id) {
        return brandRepository.brandById(id);
    }

    @Override
    public Page<BrandDTO> brandPage(BrandPageQuery brandQuery) {
        Page<BrandDTO> page = brandRepository.brandPage(brandQuery);
        markSelected(page.getRecords(), brandQuery.getMatchCategoryId());
        return page;
    }

    /**
     * 按 matchCategoryId 标记每条品牌是否已关联该分类
     *
     * @param records 品牌列表
     * @param matchCategoryId 匹配用分类 ID, 为空时全部标否
     */
    private void markSelected(List<BrandDTO> records, Long matchCategoryId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(item -> item.setIsSelected(CommonEnum.YesOrNo.getByBool(
                matchCategoryId != null && CollUtil.contains(item.getCategoryIdList(), matchCategoryId))));
    }
}
