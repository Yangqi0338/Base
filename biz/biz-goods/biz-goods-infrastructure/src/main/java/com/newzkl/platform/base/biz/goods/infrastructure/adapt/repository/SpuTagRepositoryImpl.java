package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.goods.domain.tag.SpuTagRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuTagDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuTagDO;
import com.newzkl.platform.base.biz.goods.model.tag.*;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * 商品标签结果持久化实现
 */
@Repository
@RequiredArgsConstructor
public class SpuTagRepositoryImpl implements SpuTagRepository {
    private final SpuTagDAO dao;

    @Override
    public void upsertBatch(List<SpuTagDTO> tags) {
        if (tags.isEmpty()) {
            return;
        }
        List<SpuTagDO> rows = tags.stream().map(tag -> {
            SpuTagDO row = TransferUtils.transfer(tag, SpuTagDO.class);
            row.setId(IdWorker.getId());
            return row;
        }).toList();
        dao.upsertBatch(rows);
    }

    @Override
    public List<SpuTagDTO> list(List<Long> spuIds) {
        if (spuIds.isEmpty()) {
            return List.of();
        }
        return TransferUtils.transfers(dao.selectList(Wrappers.<SpuTagDO>lambdaQuery()
                .in(SpuTagDO::getSpuId, spuIds)), SpuTagDTO.class);
    }

    @Override
    public List<SpuTagDTO> listByCodes(List<SpuTagDefinition> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        return TransferUtils.transfers(dao.selectList(Wrappers.<SpuTagDO>lambdaQuery()
                .in(SpuTagDO::getTagCode, codes)), SpuTagDTO.class);
    }

    @Override
    public void removeBatch(SpuTagDefinition code, List<Long> spuIds) {
        if (spuIds.isEmpty()) {
            return;
        }
        dao.delete(Wrappers.<SpuTagDO>lambdaQuery()
                .eq(SpuTagDO::getTagCode, code)
                .in(SpuTagDO::getSpuId, spuIds));
    }
}
