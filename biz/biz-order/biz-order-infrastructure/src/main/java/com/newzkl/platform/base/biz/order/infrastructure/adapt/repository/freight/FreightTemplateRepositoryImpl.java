package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.freight;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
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

    @Override
    public PlatformTemplate findPlatformTemplate(Long sourceId, boolean forUpdate) {
        return toTemplate(freightTemplateDAO.findPlatformTemplate(sourceId, forUpdate));
    }

    @Override
    public Long insertPlatformTemplate(Long sourceId, FreightTemplateInfo rules) {
        FreightTemplateDO row = TransferUtils.transfer(rules, FreightTemplateDO.class);
        row.setPlatformTemplateId(sourceId);
        return freightTemplateDAO.insert(row) == 1 ? row.getId() : null;
    }

    @Override
    public boolean replacePlatformRules(Long id, Long sourceId, FreightTemplateInfo rules) {
        FreightTemplateDO latest = TransferUtils.transfer(rules, FreightTemplateDO.class);
        // 以本地 ID 和上游 ID 双重定位，显式清空快照中已移除的规则。
        var update = Wrappers.<FreightTemplateDO>lambdaUpdate()
                .eq(FreightTemplateDO::getId, id)
                .eq(FreightTemplateDO::getPlatformTemplateId, sourceId)
                .set(latest.getPricingManner() == null, FreightTemplateDO::getPricingManner, null)
                .set(latest.getIsGroupCalculate() == null, FreightTemplateDO::getIsGroupCalculate, null)
                .set(latest.getIsDefault() == null, FreightTemplateDO::getIsDefault, null)
                .set(latest.getIsFreePostCondition() == null, FreightTemplateDO::getIsFreePostCondition, null)
                .set(latest.getFreePostCondition() == null, FreightTemplateDO::getFreePostCondition, null)
                .set(latest.getRegionSpec() == null, FreightTemplateDO::getRegionSpec, null);
        return freightTemplateDAO.update(latest, update) == 1;
    }

    @Override
    public List<PlatformTemplate> listPlatformTemplatesAfter(long cursor, int limit) {
        return freightTemplateDAO.selectList(Wrappers.<FreightTemplateDO>lambdaQuery()
                .isNotNull(FreightTemplateDO::getPlatformTemplateId)
                .gt(FreightTemplateDO::getId, cursor)
                .orderByAsc(FreightTemplateDO::getId).last("LIMIT " + limit))
                .stream().map(this::toTemplate).toList();
    }

    private PlatformTemplate toTemplate(FreightTemplateDO row) {
        return row == null ? null : new PlatformTemplate(row.getId(), row.getPlatformTemplateId(),
                TransferUtils.transfer(row, FreightTemplateInfo.class));
    }
}
