package com.newzkl.platform.base.biz.sys.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.sys.domain.adapt.repository.FolderRepository;
import com.newzkl.platform.base.biz.sys.infrastructure.dao.FolderDAO;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.FolderDO;
import com.newzkl.platform.base.biz.sys.model.folder.query.FolderQuery;
import com.newzkl.platform.base.biz.sys.model.folder.res.FolderRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 文件夹仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class FolderRepositoryImpl extends RepositorySupport implements FolderRepository {

    private final FolderDAO dao;

    @Override
    public Long insert(FolderRes folder) {
        FolderDO entity = TransferUtils.transfer(folder, FolderDO.class);
        dao.insert(entity);
        folder.setId(entity.getId());
        return entity.getId();
    }

    @Override
    public int updateById(FolderRes folder) {
        return dao.updateById(TransferUtils.transfer(folder, FolderDO.class));
    }

    @Override
    public List<FolderRes> list(FolderQuery query) {
        return TransferUtils.transfers(dao.selectList(dao.getLw(query)), FolderRes.class);
    }

    @Override
    public FolderRes detail(FolderQuery query) {
        return TransferUtils.transfer(getOne(dao, dao.getLw(query)), FolderRes.class);
    }

    @Override
    public int count(FolderQuery query) {
        Long count = dao.selectCount(dao.getLw(query));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int delete(FolderQuery query) {
        return dao.delete(dao.getLw(query));
    }

    @Override
    public int incrCount(Long accountId, Long folderId, int delta) {
        BaseLambdaQueryWrapper<FolderDO> wrapper = new BaseLambdaQueryWrapper<>(FolderDO.class)
                .notEmptyEq(FolderDO::getAccountId, accountId)
                .notEmptyEq(FolderDO::getId, folderId);
        // GREATEST 防止乱序/重复消费导致计数为负
        return dao.update(null, wrapper.toUpdate()
                .setSql("`count` = GREATEST(`count` + ({0}), 0)", delta));
    }
}
