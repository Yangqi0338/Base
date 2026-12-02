package com.newzkl.platform.base.biz.sys.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.sys.domain.adapt.repository.FolderRepository;
import com.newzkl.platform.base.biz.sys.domain.service.FolderDomain;
import com.newzkl.platform.base.biz.sys.model.folder.event.FolderCountEvent;
import com.newzkl.platform.base.biz.sys.model.folder.query.FolderQuery;
import com.newzkl.platform.base.biz.sys.model.folder.req.FolderSaveReq;
import com.newzkl.platform.base.biz.sys.model.folder.res.FolderRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 文件夹领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FolderDomainImpl implements FolderDomain {

    private final FolderRepository repository;

    @Override
    public List<FolderRes> list(Long accountId, FolderEnum.Type type) {
        defaultFolderId(accountId, type);
        FolderQuery query = accountQuery(accountId, type);
        query.addSortField(FolderQuery.SortField.DEFAULT);
        return repository.list(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(Long accountId, FolderSaveReq req) {
        String name = req.getName().trim();
        FolderQuery sameName = accountQuery(accountId, req.getType());
        sameName.setName(name);
        FolderRes duplicate = repository.detail(sameName);
        if (duplicate != null && !Objects.equals(duplicate.getId(), req.getId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "文件夹名称已存在");
        }
        if (req.getId() == null) {
            FolderRes folder = new FolderRes();
            folder.setAccountId(accountId);
            folder.setType(req.getType());
            folder.setName(name);
            folder.setIcon(req.getIcon());
            folder.setSort(req.getSort() == null ? 0 : req.getSort());
            folder.setCount(0);
            folder.setIsDefault(CommonEnum.YesOrNo.NO);
            return repository.insert(folder);
        }
        FolderRes existing = require(accountId, req.getType(), req.getId());
        ThrowsException.isTrue(existing.getIsDefault() == CommonEnum.YesOrNo.YES,
                BaseErrorCode.PARAM, "默认文件夹不可编辑");
        FolderRes update = new FolderRes();
        update.setId(existing.getId());
        update.setName(name);
        update.setIcon(req.getIcon());
        update.setSort(req.getSort());
        repository.updateById(update);
        return existing.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long accountId, Long id) {
        FolderQuery query = accountQuery(accountId, null);
        query.setId(id);
        FolderRes folder = repository.detail(query);
        ThrowsException.isNull(folder, BaseErrorCode.NODATA, "文件夹不存在");
        ThrowsException.isTrue(folder.getIsDefault() == CommonEnum.YesOrNo.YES,
                BaseErrorCode.PARAM, "默认文件夹不可删除");
        ThrowsException.isTrue(folder.getCount() != null && folder.getCount() > 0,
                BaseErrorCode.PARAM, "文件夹内仍有内容，请先移出或删除");
        repository.delete(query);
    }

    @Override
    public Long defaultFolderId(Long accountId, FolderEnum.Type type) {
        FolderRes existing = findDefault(accountId, type);
        if (existing != null) {
            return existing.getId();
        }
        FolderRes folder = new FolderRes();
        folder.setAccountId(accountId);
        folder.setType(type);
        folder.setName(type.getDefaultName());
        folder.setSort(0);
        folder.setCount(0);
        folder.setIsDefault(CommonEnum.YesOrNo.YES);
        try {
            return repository.insert(folder);
        } catch (DuplicateKeyException e) {
            // 并发懒建: 唯一索引已拦下重复默认文件夹, 回读已有行
            FolderRes created = findDefault(accountId, type);
            ThrowsException.isNull(created, BaseErrorCode.BUSY, "默认文件夹创建失败，请重试");
            return created.getId();
        }
    }

    @Override
    public FolderRes require(Long accountId, FolderEnum.Type type, Long id) {
        FolderQuery query = accountQuery(accountId, type);
        query.setId(id);
        FolderRes folder = repository.detail(query);
        ThrowsException.isNull(folder, BaseErrorCode.NODATA, "文件夹不存在");
        return folder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyCount(FolderCountEvent event) {
        if (event == null || event.getAccountId() == null || CollUtil.isEmpty(event.getItems())) {
            return;
        }
        for (FolderCountEvent.Item item : event.getItems()) {
            if (item.getFolderId() == null || item.getDelta() == null || item.getDelta() == 0) {
                continue;
            }
            int rows = repository.incrCount(event.getAccountId(), item.getFolderId(), item.getDelta());
            if (rows == 0) {
                log.warn("[sys][folder-count] 文件夹不存在或不属于账号, 跳过 accountId={} folderId={} delta={}",
                        event.getAccountId(), item.getFolderId(), item.getDelta());
            }
        }
    }

    private FolderRes findDefault(Long accountId, FolderEnum.Type type) {
        FolderQuery query = accountQuery(accountId, type);
        query.setIsDefault(CommonEnum.YesOrNo.YES);
        return repository.detail(query);
    }

    private FolderQuery accountQuery(Long accountId, FolderEnum.Type type) {
        FolderQuery query = new FolderQuery();
        query.setAccountId(accountId);
        query.setType(type);
        return query;
    }
}
