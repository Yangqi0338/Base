package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;

import java.util.List;

/**
 * 素材关联持久化端口
 *
 * <p>每方法单一持久化动作; 业务合法性由 {@code MaterialRelationDomain} 判定</p>
 *
 * @author KC
 */
public interface MaterialRelationRepository {

    /**
     * 查业务对象的素材关联 (按顺序升序)
     *
     * @param type  业务类型
     * @param bizId 业务主键
     * @return 关联列表, 无匹配返回空列表
     */
    List<MaterialRelationDTO> listByBiz(MaterialEnum.BizType type, Long bizId);

    /**
     * 批量查业务对象的素材关联
     *
     * @param type   业务类型
     * @param bizIds 业务主键列表
     * @return 关联列表, 无匹配返回空列表
     */
    List<MaterialRelationDTO> listByBizIds(MaterialEnum.BizType type, List<Long> bizIds);

    /**
     * 按素材主键批量查关联 (用于一素材一业务的唯一性校验)
     *
     * @param type        业务类型
     * @param materialIds 素材主键列表
     * @return 关联列表, 无匹配返回空列表
     */
    List<MaterialRelationDTO> listByMaterialIds(MaterialEnum.BizType type, List<Long> materialIds);

    /**
     * 查素材的全部关联 (不限业务类型)
     *
     * @param materialId 素材主键
     * @return 关联列表, 无匹配返回空列表
     */
    List<MaterialRelationDTO> listByMaterialId(Long materialId);

    /**
     * 统计素材被引用次数 (不限业务类型, 供删除守卫)
     *
     * @param materialId 素材主键
     * @return 关联条数
     */
    int countByMaterialId(Long materialId);

    /**
     * 删除业务对象的全部素材关联
     *
     * @param type  业务类型
     * @param bizId 业务主键
     * @return 删除行数
     */
    int deleteByBiz(MaterialEnum.BizType type, Long bizId);

    /**
     * 删除素材的全部关联
     *
     * @param materialId 素材主键
     * @return 删除行数
     */
    int deleteByMaterialId(Long materialId);

    /**
     * 批量写入素材关联
     *
     * @param relations 关联列表
     */
    void insertBatch(List<MaterialRelationDTO> relations);
}
