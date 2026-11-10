package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.freight;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.order.infrastructure.dao.FreightTemplateDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateDTO;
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
    public Long save(FreightTemplateDTO freightTemplate) {
        FreightTemplateDO freightTemplateDO = TransferUtils.transfer(freightTemplate, FreightTemplateDO.class);
        freightTemplateDAO.insert(freightTemplateDO);
        return freightTemplateDO.getId();
    }

    @Override
    public FreightTemplateDTO findById(Long id) {
        FreightTemplateDO freightTemplateDO = freightTemplateDAO.selectById(id);
        return TransferUtils.transfer(freightTemplateDO, FreightTemplateDTO.class);
    }

    @Override
    public void update(FreightTemplateDTO freightTemplate) {
        FreightTemplateDO freightTemplateDO = TransferUtils.transfer(freightTemplate, FreightTemplateDO.class);
        freightTemplateDAO.updateById(freightTemplateDO);
    }

    @Override
    public void deleteByIds(List<Long> idList) {
        freightTemplateDAO.deleteByIds(idList);
    }

    @Override
    public Page<FreightTemplateVO> page(FreightTemplateQuery query) {
        Page<FreightTemplateDO> page = freightTemplateDAO.selectPage(
                RepositorySupport.page(query), freightTemplateDAO.getLw(query));
        return TransferUtils.transferPage(page, FreightTemplateVO.class);
    }
}
