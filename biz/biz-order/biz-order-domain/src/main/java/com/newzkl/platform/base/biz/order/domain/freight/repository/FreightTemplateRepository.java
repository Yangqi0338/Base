package com.newzkl.platform.base.biz.order.domain.freight.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateDTO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateQuery;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateVO;

import java.util.List;

/**
 * 运费模板仓储接口
 *
 * @author KC
 */
public interface FreightTemplateRepository {

    /**
     * 保存运费模板
     */
    Long save(FreightTemplateDTO freightTemplate);

    /**
     * 根据ID查询运费模板
     */
    FreightTemplateDTO findById(Long id);

    /**
     * 更新运费模板
     */
    void update(FreightTemplateDTO freightTemplate);

    /**
     * 根据ID列表删除运费模板
     */
    void deleteByIds(List<Long> idList);

    /**
     * 分页查询运费模板
     */
    Page<FreightTemplateVO> page(FreightTemplateQuery query);
}