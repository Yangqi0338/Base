package com.newzkl.platform.base.biz.order.domain.freight.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateDTO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateQuery;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateVO;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;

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

    /** 本地副本主键、平台来源主键及完整规则。 */
    record PlatformTemplate(Long id, Long sourceId, FreightTemplateInfo rules) {}

    /** 唯一键冲突后使用当前读获取已提交的副本。 */
    PlatformTemplate findPlatformTemplate(Long sourceId, boolean currentRead);

    /** 创建平台模板副本，写入失败时返回空。 */
    Long insertPlatformTemplate(Long sourceId, FreightTemplateInfo rules);

    /** 本地主键和来源主键均匹配时，完整替换规则。 */
    boolean replacePlatformRules(Long id, Long sourceId, FreightTemplateInfo rules);

    /** 按本地主键升序读取游标之后的平台副本。 */
    List<PlatformTemplate> listPlatformTemplatesAfter(long cursor, int limit);
}
