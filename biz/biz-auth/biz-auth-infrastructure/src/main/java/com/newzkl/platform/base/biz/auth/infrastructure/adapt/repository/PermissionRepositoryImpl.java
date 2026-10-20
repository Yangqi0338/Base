package com.newzkl.platform.base.biz.auth.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.auth.domain.adapt.repository.PermissionRepository;
import com.newzkl.platform.base.biz.auth.infrastructure.dao.PermissionDAO;
import com.newzkl.platform.base.biz.auth.infrastructure.entity.PermissionDO;
import com.newzkl.platform.base.biz.auth.infrastructure.entity.RoleDO;
import com.newzkl.platform.base.biz.auth.model.permission.dto.RoleDTO;
import com.newzkl.platform.base.biz.auth.model.permission.req.PermissionQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.PermissionEnum;
import com.newzkl.platform.base.biz.auth.model.permission.dto.PermissionDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 权限仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class PermissionRepositoryImpl extends RepositorySupport implements PermissionRepository {

    private final PermissionDAO permissionDAO;

    @Override
    public Long insert(PermissionDTO dto) {
        PermissionDO entity = TransferUtils.transfer(dto, PermissionDO::new);
        permissionDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public void update(PermissionDTO dto) {
        permissionDAO.updateById(TransferUtils.transfer(dto, PermissionDO::new));
    }

    @Override
    public void softDeleteByIds(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        permissionDAO.deleteByIds(ids);
    }

    @Override
    public PermissionDTO getById(Long id) {
        return TransferUtils.transfer(permissionDAO.selectById(id), PermissionDTO::new);
    }

    @Override
    public PermissionDTO getByCode(AccountEnum.Client client, String code) {
        PermissionQuery query = new PermissionQuery();
        query.setClient(client);
        query.setCode(code);
        PermissionDO entity = permissionDAO.selectOne(permissionDAO.getLw(query));
        return TransferUtils.transfer(entity, PermissionDTO::new);
    }

    @Override
    public List<PermissionDTO> listByType(AccountEnum.Client client, PermissionEnum.Type type) {
        PermissionQuery query = new PermissionQuery();
        query.setClient(client);
        query.setType(type);
        List<PermissionDO> list = permissionDAO.selectList(permissionDAO.getLw(query));
        return TransferUtils.transfers(list, PermissionDTO::new);
    }

    @Override
    public List<PermissionDTO> listByIds(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return List.of();
        }
        return TransferUtils.transfers(permissionDAO.selectByIds(ids), PermissionDTO::new);
    }

    @Override
    public List<PermissionDTO> listByCodes(Collection<String> codes) {
        if (CollUtil.isEmpty(codes)) {
            return List.of();
        }
        PermissionQuery query = new PermissionQuery();
        query.setCodes(codes);
        return TransferUtils.transfers(permissionDAO.selectList(permissionDAO.getLw(query)), PermissionDTO::new);
    }

    @Override
    public Page<PermissionDTO> page(PermissionQuery query) {
        Page<PermissionDO> pageList = permissionDAO.selectPage(RepositorySupport.page(query), permissionDAO.getLw(query));
        return TransferUtils.transferPage(pageList, PermissionDTO::new);
    }
}
