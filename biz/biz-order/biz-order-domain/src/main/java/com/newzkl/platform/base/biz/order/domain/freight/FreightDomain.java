package com.newzkl.platform.base.biz.order.domain.freight;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateDTO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateQuery;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateReq;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateVO;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;
import java.util.Map;

/**
 * 运费领域服务
 *
 * <p>负责：
 * 1. 运费模板管理（CRUD）
 * 2. 运费计算（本地模板 + 第三方货盘）</p>
 *
 * @author KC
 */
public interface FreightDomain {

    // ==================== 运费模板管理 ====================

    /**
     * 运费模板保存
     */
    Long freightTemplateSave(FreightTemplateReq req);

    /**
     * 运费模板实体
     */
    FreightTemplateDTO freightTemplate(Long templateId);

    /**
     * 运费模板编辑
     */
    void freightTemplateEdit(FreightTemplateReq req);

    /**
     * 运费模板删除
     */
    void freightTemplateDelete(List<Long> idList);

    /**
     * 运费模板分页
     */
    Page<FreightTemplateVO> freightTemplatePage(FreightTemplateQuery query);

    // ==================== 运费计算 ====================

    /**
     * 计算运费
     *
     * @param command 运费计算命令
     * @return 运费金额（分）
     */
    Money calculateFreight(FreightCalcCommand command);

    /**
     * 批量计算运费
     *
     * @param commands 运费计算命令列表
     * @return 运费金额映射（key: spuId, value: 运费金额）
     */
    Map<Long, Money> batchCalculateFreight(List<FreightCalcCommand> commands);
}