package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 素材仓储实现
 *
 * @author Reach
 */
@Repository
@RequiredArgsConstructor
public class MaterialRepositoryImpl extends RepositorySupport implements MaterialRepository {

    private final MaterialDAO dao;

    @Override
    public Long save(MaterialDTO material) {
        MaterialDO entity = TransferUtils.transfer(material, MaterialDO.class);
        entity.setMaterialNo(null);
        entity.preInsert();
        dao.insert(entity);
        TransferUtils.transfer(entity, material);
        return entity.getId();
    }

    @Override
    public Page<MaterialDTO> page(MaterialQuery query) {
        query.setIsNormal(CommonEnum.YesOrNo.getByBool(query.getBizType() == null));
        Page<MaterialDO> page = dao.selectPage(RepositorySupport.page(query), dao.getLw(query));
        return TransferUtils.transferPage(page, MaterialDTO.class);
    }

    @Override
    public List<MaterialDTO> list(MaterialQuery query) {
        return TransferUtils.transfers(dao.selectList(dao.getLw(query)), MaterialDTO.class);
    }

    @Override
    public MaterialDTO detail(Long id) {
        return TransferUtils.transfer(dao.selectById(id), MaterialDTO.class);
    }

    @Override
    public MaterialDTO detail(MaterialQuery query) {
        return TransferUtils.transfer(getOne(dao, dao.getLw(query)), MaterialDTO.class);
    }

    @Override
    public int count(MaterialQuery query) {
        Long count = dao.selectCount(dao.getLw(query));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int updateContent(MaterialDTO material) {
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(material.getAccountId());
        query.setMaterialNo(material.getMaterialNo());
        MaterialDO entity = TransferUtils.transfer(material, MaterialDO.class);
        entity.preInsert();
        return dao.update(entity, dao.getLw(query));
    }

    @Override
    public int updateAuditState(Long materialId, AuditEnum.State targetState, List<AuditEnum.State> expectedStates,
                                LocalDateTime auditTime, String reason) {
        MaterialQuery query = new MaterialQuery();
        query.setAuditStateList(expectedStates);
        query.setId(materialId);
        // 因为reason可能要置空，所以使用updateWrapper
        return dao.update(new MaterialDO(), dao.getLw(query).toUpdate()
                .set(MaterialDO::getAuditState, targetState)
                .set(MaterialDO::getAuditTime, auditTime)
                .set(MaterialDO::getLastRefuseReason, reason));
    }

    @Override
    public int delete(MaterialQuery query) {
        return dao.delete(dao.getLw(query));
    }

    @Override
    public int moveFolder(Long accountId, List<Long> materialIds, Long fromFolderId, Long toFolderId) {
        if (materialIds == null || materialIds.isEmpty()) {
            return 0;
        }
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialDO.class);
        wrapper.eq(MaterialDO::getAccountId, accountId);
        wrapper.in(MaterialDO::getId, materialIds);
        if (fromFolderId == null) {
            wrapper.isNull(MaterialDO::getFolderId);
        } else {
            wrapper.eq(MaterialDO::getFolderId, fromFolderId);
        }
        return dao.update(null, wrapper.toUpdate().set(MaterialDO::getFolderId, toFolderId));
    }
}
