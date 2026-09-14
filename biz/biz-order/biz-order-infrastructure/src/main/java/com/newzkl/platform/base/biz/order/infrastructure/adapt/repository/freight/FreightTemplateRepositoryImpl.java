package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.freight;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.order.infrastructure.dao.FreightTemplateDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplate;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateQuery;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 运费模板仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class FreightTemplateRepositoryImpl extends RepositorySupport implements FreightTemplateRepository {

    private final FreightTemplateDAO freightTemplateDAO;

    @Override
    public Long save(FreightTemplate freightTemplate) {
        FreightTemplateDO freightTemplateDO = TransferUtils.transfer(freightTemplate, FreightTemplateDO.class);
        freightTemplateDAO.insert(freightTemplateDO);
        return freightTemplateDO.getId();
    }

    @Override
    public FreightTemplate findById(Long id) {
        FreightTemplateDO freightTemplateDO = freightTemplateDAO.selectById(id);
        return TransferUtils.transfer(freightTemplateDO, FreightTemplate.class);
    }

    @Override
    public void update(FreightTemplate freightTemplate) {
        FreightTemplateDO freightTemplateDO = TransferUtils.transfer(freightTemplate, FreightTemplateDO.class);
        freightTemplateDAO.updateById(freightTemplateDO);
    }

    @Override
    public void deleteByIds(List<Long> idList) {
        freightTemplateDAO.deleteBatchIds(idList);
    }

    @Override
    public Page<FreightTemplateVO> page(FreightTemplateQuery query) {
        LambdaQueryWrapper<FreightTemplateDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FreightTemplateDO::getDelFlag, 0);
        wrapper.eq(query.getAccountId() != null, FreightTemplateDO::getAccountId, query.getAccountId());
        wrapper.like(query.getName() != null, FreightTemplateDO::getName, query.getName());
        wrapper.orderByDesc(FreightTemplateDO::getCreateTime);

        Page<FreightTemplateDO> page = freightTemplateDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, FreightTemplateVO.class);
    }
}