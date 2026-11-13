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
    public void upsert(SpuTagDTO tag) {
        SpuTagDO row = TransferUtils.transfer(tag, SpuTagDO.class);
        row.setId(IdWorker.getId());
        dao.upsert(row);
    }

    @Override
    public void remove(Long spuId, SpuTagDefinition code) {
        dao.delete(Wrappers.<SpuTagDO>lambdaQuery().eq(SpuTagDO::getSpuId, spuId).eq(SpuTagDO::getTagCode, code));
    }

    @Override
    public List<SpuTagDTO> list(List<Long> spuIds) {
        if (spuIds.isEmpty()) {
            return List.of();
        }
        return TransferUtils.transfers(dao.selectList(Wrappers.<SpuTagDO>lambdaQuery()
                .in(SpuTagDO::getSpuId, spuIds)), SpuTagDTO.class);
    }
}
