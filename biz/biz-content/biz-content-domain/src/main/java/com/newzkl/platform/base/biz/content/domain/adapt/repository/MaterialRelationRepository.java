package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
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
     * 查业务对象的素材关联
     *
     * @param query 查询
     * @return 关联列表, 无匹配返回空列表
     */
    List<MaterialRelationDTO> list(MaterialRelationQuery query);

    /**
     * 统计素材被引用次数 (不限业务类型, 供删除守卫)
     *
     * @param query 素材主键
     * @return 关联条数
     */
    int count(MaterialRelationQuery query);

    /**
     * 删除业务对象的全部素材关联
     *
     * @param query 查询
     * @return 删除行数
     */
    int delete(MaterialRelationQuery query);

    /**
     * 批量写入素材关联
     *
     * @param relations 关联列表
     */
    void insertBatch(List<MaterialRelationDTO> relations);

    /**
     * 按条件更新素材关联
     *
     * @param query 查询条件
     * @param relation 待更新的非空字段
     * @return 影响行数
     */
    int update(MaterialRelationQuery query, MaterialRelationDTO relation);
}
