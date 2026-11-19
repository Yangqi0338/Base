package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialRelationDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialRelationDO;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 素材关联仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class MaterialRelationRepositoryImpl extends RepositorySupport implements MaterialRelationRepository {

    private final MaterialRelationDAO dao;

    @Override
    public List<MaterialRelationDTO> list(MaterialRelationQuery query) {
        return TransferUtils.transfers(dao.selectList(dao.getLw(query)), MaterialRelationDTO.class);
    }

    @Override
    public int count(MaterialRelationQuery query) {
        Long count = dao.selectCount(dao.getLw(query));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int delete(MaterialRelationQuery query) {
        return dao.delete(dao.getLw(query));
    }

    @Override
    public void insertBatch(List<MaterialRelationDTO> relations) {
        if (relations == null || relations.isEmpty()) {
            return;
        }
        List<MaterialRelationDO> entities = TransferUtils.transfers(relations, MaterialRelationDO.class, (dto, DO) -> {
            DO.preInsert();
        });
        dao.insert(entities);
    }

    @Override
    public int update(MaterialRelationQuery query, MaterialRelationDTO relation) {
        MaterialRelationDO entity = TransferUtils.transfer(relation, MaterialRelationDO.class);
        return dao.update(entity, dao.getLw(query));
    }

}
