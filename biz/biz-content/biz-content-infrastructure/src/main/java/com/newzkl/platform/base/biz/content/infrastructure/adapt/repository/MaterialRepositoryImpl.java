package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.material.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialSource;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

/**
 * 素材仓储实现
 *
 * <p>媒体类型与来源以码值落库, 出入参枚举与码值之间的转换只在本类收敛</p>
 *
 * @author Reach
 */
@Repository
@RequiredArgsConstructor
public class MaterialRepositoryImpl implements MaterialRepository {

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
        // 链式经过 MP 的 eq 后会退化为 LambdaQueryWrapper, 用其接收以兼容后续条件
        LambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<MaterialDO>()
                .eq(MaterialDO::getAccountId, accountId)
                .eq(query.getMediaType() != null, MaterialDO::getMediaType, mediaTypeCode(query))
                .orderByDesc(MaterialDO::getId);
        Page<MaterialDO> page = dao.selectPage(RepositorySupport.page(query), wrapper);
        Page<MaterialDTO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toDTO).toList());
        return result;
    }

    @Override
    public int countByAccount(Long accountId) {
        Long count = dao.selectCount(new BaseLambdaQueryWrapper<MaterialDO>()
                .eq(MaterialDO::getAccountId, accountId));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public List<String> listDisplayNames(Long accountId) {
        return dao.selectList(new BaseLambdaQueryWrapper<MaterialDO>()
                        .eq(MaterialDO::getAccountId, accountId))
                .stream().map(MaterialDO::getName).filter(Objects::nonNull).toList();
    }

    @Override
    public List<String> existsUrls(Long accountId, List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<MaterialDO>()
                        .eq(MaterialDO::getAccountId, accountId)
                        .in(MaterialDO::getUrl, urls))
                .stream().map(MaterialDO::getUrl).toList();
    }

    @Override
    public List<String> existsSourceBizNos(Long accountId, List<String> sourceBizNos) {
        if (sourceBizNos == null || sourceBizNos.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<MaterialDO>()
                        .eq(MaterialDO::getAccountId, accountId)
                        .isNotNull(MaterialDO::getSourceBizNo)
                        .in(MaterialDO::getSourceBizNo, sourceBizNos))
                .stream().map(MaterialDO::getSourceBizNo).filter(Objects::nonNull).distinct().toList();
    }

    @Override
    public int markDeleted(Long accountId, String materialNo) {
        return dao.delete(new BaseLambdaQueryWrapper<MaterialDO>()
                .eq(MaterialDO::getAccountId, accountId)
                .eq(MaterialDO::getMaterialNo, materialNo));
    }

    /**
     * 取媒体类型查询码值
     *
     * @param query 查询条件
     * @return 媒体类型码值, 未指定返回 null
     */
    private Integer mediaTypeCode(MaterialQuery query) {
        return query.getMediaType() == null ? null : query.getMediaType().getCode();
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
        entity.setMediaType(material.getMediaType() == null ? null : material.getMediaType().getCode());
        entity.setSource(material.getSource() == null ? null : material.getSource().getCode());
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
        material.setMediaType(MaterialMediaType.getByCode(entity.getMediaType()));
        material.setSource(MaterialSource.getByCode(entity.getSource()));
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