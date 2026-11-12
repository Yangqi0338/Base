package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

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
        MaterialDO entity = toEntity(material);
        dao.insert(entity);
        // 回填数据库侧生成的主键与创建时间, 调用方据此返回上传时间
        material.setId(entity.getId());
        material.setCreateTime(entity.getCreateTime());
        return entity.getId();
    }

    @Override
    public Page<MaterialDTO> page(Long accountId, MaterialQuery query) {
        query.setAccountId(accountId);
        // 素材分页固定按主键倒序, 原 getLwByPage 内排序改由查询对象标记表达
        query.setOrderByIdDesc(true);
        BaseLambdaQueryWrapper<MaterialDO> wrapper = dao.getLw(query);
        // 业务类型严格区分: 未传表示只查普通素材, 传值按类型过滤
        wrapper.isNull(query.getBizType() == null, MaterialDO::getBizType);
        Page<MaterialDO> page = dao.selectPage(RepositorySupport.page(query), wrapper);
        Page<MaterialDTO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toDTO).toList());
        return result;
    }

    @Override
    public int countByAccount(Long accountId) {
        Long count = dao.selectCount(dao.getLw(accountQuery(accountId)));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int countOrdinaryByAccount(Long accountId) {
        BaseLambdaQueryWrapper<MaterialDO> wrapper = dao.getLw(accountQuery(accountId));
        wrapper.isNull(MaterialDO::getBizType);
        Long count = dao.selectCount(wrapper);
        return count == null ? 0 : count.intValue();
    }

    @Override
    public List<String> listDisplayNames(Long accountId) {
        return dao.selectList(dao.getLw(accountQuery(accountId)))
                .stream().map(MaterialDO::getName).filter(Objects::nonNull).toList();
    }

    @Override
    public List<String> existsUrls(Long accountId, MaterialEnum.BizType bizType, List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setUrls(urls);
        query.setBizType(bizType);
        BaseLambdaQueryWrapper<MaterialDO> wrapper = dao.getLw(query);
        wrapper.isNull(bizType == null, MaterialDO::getBizType);
        return dao.selectList(wrapper)
                .stream().map(MaterialDO::getUrl).toList();
    }

    @Override
    public MaterialDTO findByUrl(Long accountId, MaterialEnum.BizType bizType, String url) {
        MaterialDO entity = getOne(dao, urlQuery(accountId, bizType, url));
        return entity == null ? null : toDTO(entity);
    }

    @Override
    public MaterialDTO findByUrlForUpdate(Long accountId, MaterialEnum.BizType bizType, String url) {
        BaseLambdaQueryWrapper<MaterialDO> wrapper = urlQuery(accountId, bizType, url);
        wrapper.last("FOR UPDATE");
        MaterialDO entity = CollUtil.getFirst(dao.selectList(wrapper));
        return entity == null ? null : toDTO(entity);
    }

    private BaseLambdaQueryWrapper<MaterialDO> urlQuery(Long accountId, MaterialEnum.BizType bizType, String url) {
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialDO.class);
        wrapper.eq(MaterialDO::getAccountId, accountId)
                .eq(MaterialDO::getUrl, url)
                .eq(bizType != null, MaterialDO::getBizType, bizType)
                .isNull(bizType == null, MaterialDO::getBizType);
        return wrapper;
    }

    @Override
    public List<String> existsSourceBizNos(Long accountId, List<String> sourceBizNos) {
        if (sourceBizNos == null || sourceBizNos.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setSourceBizNos(sourceBizNos);
        return dao.selectList(dao.getLw(query))
                .stream().map(MaterialDO::getSourceBizNo).filter(Objects::nonNull).distinct().toList();
    }

    @Override
    public MaterialDTO findByNo(Long accountId, String materialNo) {
        MaterialQuery query = accountQuery(accountId);
        query.setMaterialNo(materialNo);
        MaterialDO entity = getOne(dao, dao.getLw(query));
        return entity == null ? null : toDTO(entity);
    }

    @Override
    public List<MaterialDTO> listByNos(Long accountId, List<String> materialNos) {
        if (materialNos == null || materialNos.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<MaterialDO>()
                        .eq(MaterialDO::getAccountId, accountId)
                        .in(MaterialDO::getMaterialNo, materialNos))
                .stream().map(this::toDTO).toList();
    }

    @Override
    public int updateContent(MaterialDTO material) {
        return dao.update(new MaterialDO(), dao.getUpdateLw(material.getAccountId(), material.getMaterialNo())
                .set(MaterialDO::getName, material.getName())
                .set(MaterialDO::getUrl, material.getUrl())
                .set(MaterialDO::getFormat, material.getFormat())
                .set(MaterialDO::getSizeBytes, material.getSizeBytes())
                .set(MaterialDO::getWidth, material.getWidth())
                .set(MaterialDO::getHeight, material.getHeight())
                .set(MaterialDO::getDurationMs, material.getDurationMs())
                .set(MaterialDO::getCoverUrl, material.getCoverUrl()));
    }

    @Override
    public List<MaterialDTO> listByIds(Long accountId, List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setIdList(idList);
        return dao.selectList(dao.getLw(query))
                .stream().map(this::toDTO).toList();
    }

    @Override
    public List<MaterialDTO> listByIdsForUpdate(Long accountId, List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setIdList(idList);
        BaseLambdaQueryWrapper<MaterialDO> wrapper = dao.getLw(query);
        wrapper.last("FOR UPDATE");
        return dao.selectList(wrapper).stream().map(this::toDTO).toList();
    }

    @Override
    public List<MaterialDTO> listByIds(List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<MaterialDO>()
                        .in(MaterialDO::getId, idList))
                .stream().map(this::toDTO).toList();
    }

    @Override
    public int markDeleted(Long accountId, List<String> materialNos) {
        if (materialNos == null || materialNos.isEmpty()) {
            return 0;
        }
        return dao.delete(new BaseLambdaQueryWrapper<MaterialDO>()
                .eq(MaterialDO::getAccountId, accountId)
                .in(MaterialDO::getMaterialNo, materialNos));
    }

    /**
     * 构造账号维度素材查询条件
     *
     * @param accountId 账号 ID
     * @return 查询条件
     */
    private static MaterialQuery accountQuery(Long accountId) {
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(accountId);
        return query;
    }

    /**
     * 持久化数据转实体
     *
     * @param material 素材持久化数据
     * @return 素材实体
     */
    private MaterialDO toEntity(MaterialDTO material) {
        MaterialDO entity = new MaterialDO();
        entity.setMaterialNo(material.getMaterialNo());
        entity.setAccountId(material.getAccountId());
        entity.setMediaType(material.getMediaType());
        entity.setSource(material.getSource());
        entity.setBizType(material.getBizType());
        entity.setName(material.getName());
        entity.setUrl(material.getUrl());
        entity.setFormat(material.getFormat());
        entity.setSizeBytes(material.getSizeBytes());
        entity.setWidth(material.getWidth());
        entity.setHeight(material.getHeight());
        entity.setDurationMs(material.getDurationMs());
        entity.setCoverUrl(material.getCoverUrl());
        entity.setSourceBizNo(material.getSourceBizNo());
        return entity;
    }

    /**
     * 实体转持久化数据
     *
     * @param entity 素材实体
     * @return 素材持久化数据
     */
    private MaterialDTO toDTO(MaterialDO entity) {
        MaterialDTO material = new MaterialDTO();
        material.setId(entity.getId());
        material.setMaterialNo(entity.getMaterialNo());
        material.setAccountId(entity.getAccountId());
        material.setMediaType(entity.getMediaType());
        material.setSource(entity.getSource());
        material.setBizType(entity.getBizType());
        material.setName(entity.getName());
        material.setUrl(entity.getUrl());
        material.setFormat(entity.getFormat());
        material.setSizeBytes(entity.getSizeBytes());
        material.setWidth(entity.getWidth());
        material.setHeight(entity.getHeight());
        material.setDurationMs(entity.getDurationMs());
        material.setCoverUrl(entity.getCoverUrl());
        material.setSourceBizNo(entity.getSourceBizNo());
        material.setCreateTime(entity.getCreateTime());
        return material;
    }
}
