package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SkuDO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SPU 仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class SpuRepositoryImpl extends RepositorySupport implements SpuRepository {

    /** 游标分页单页最大条数（防止调用方传入超大 limit）
     */
    private static final int PAGE_LIMIT_MAX = 200;

    private final SpuDAO spuDAO;
    private final SkuDAO skuDAO;

    /**
     * DTO → DO
     *
     * @param spu SPU 操作对象
     * @return 实体
     */
    private static SpuDO toDO(SpuDTO spu) {
        SpuDO spuDO = TransferUtils.transfer(spu, SpuDO::new);
        spuDO.setSaleAttribute(spu.getSpuSaleAttributeList());
        spuDO.setParamAttribute(spu.getSpuParamAttributeList());
        return spuDO;
    }

    /**
     * DO → DTO: JSON 属性列回填模型字段
     *
     * @param spuDO SPU 实体, 可为 null
     * @return 操作对象, 入参为 null 时返回 null
     */
    private static SpuDTO toDTO(SpuDO spuDO) {
        if (spuDO == null) {
            return null;
        }
        SpuDTO spuDTO = TransferUtils.transfer(spuDO, SpuDTO.class);
        spuDTO.setSpuSaleAttributeList(spuDO.getSaleAttribute());
        spuDTO.setSpuParamAttributeList(spuDO.getParamAttribute());
        return spuDTO;
    }

    @Override
    public Long spuSave(SpuDTO spu) {
        SpuDO spuDO = toDO(spu);
        spuDO.preInsert();
        spuDAO.insert(spuDO);
        return spuDO.getId();
    }

    @Override
    public SpuDTO detail(Long id) {
        return toDTO(spuDAO.selectById(id));
    }

    @Override
    public int spuUpdate(SpuDTO spu) {
        SpuDO spuDO = toDO(spu);
        spuDO.preUpdate();
        return spuDAO.updateById(spuDO);
    }

    @Override
    public int increaseSellNum(Long spuId, int delta) {
        if (spuId == null || delta <= 0) {
            return 0;
        }
        return spuDAO.update(null, Wrappers.<SpuDO>lambdaUpdate()
                .eq(SpuDO::getId, spuId)
                .setSql("sell_num = IFNULL(sell_num, 0) + " + delta));
    }

    @Override
    public int spuAuditStateEdit(SpuDTO spu, List<AuditEnum.State> expectAuditStateList, boolean clearLastRefuseReason) {
        SpuDO spuDO = toDO(spu);
        spuDO.preUpdate();
        // 条件更新: where id + audit_state in (期望态), 实现审核态乐观跃迁
        LambdaUpdateWrapper<SpuDO> updateWrapper = Wrappers.<SpuDO>lambdaUpdate()
                .eq(SpuDO::getId, spu.getId())
                .in(SpuDO::getAuditState, expectAuditStateList);
        if (clearLastRefuseReason) {
            // null 字段不会被实体更新写入, 清空拒绝原因必须显式 SET NULL
            updateWrapper.set(SpuDO::getLastRefuseReason, null);
        }
        return spuDAO.update(spuDO, updateWrapper);
    }

    @Override
    public int spuPurchasePriceEdit(SpuDTO spu) {
        SpuDO spuDO = toDO(spu);
        spuDO.preUpdate();
        LambdaUpdateWrapper<SpuDO> updateWrapper = Wrappers.<SpuDO>lambdaUpdate()
                .eq(SpuDO::getId, spu.getId())
                .eq(SpuDO::getChannelType, SpuEnum.ChannelType.SELECTION);
        return spuDAO.update(spuDO, updateWrapper);
    }

    @Override
    public void deleteByQuery(SpuQuery spuQuery) {
        spuDAO.delete(spuDAO.getLw(spuQuery));
    }

    @Override
    public SpuDTO detail(SpuQuery spuQuery) {
        return toDTO(getOne(spuDAO, spuDAO.getLw(spuQuery)));
    }

    @Override
    public List<SpuDTO> listSelect(SpuQuery spuQuery) {
        return TransferUtils.transfers(spuDAO.selectList(spuDAO.getLw(spuQuery)), SpuRepositoryImpl::toDTO);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size) {
        int limit = size == null || size <= 0 ? PAGE_LIMIT_MAX : Math.min(size, PAGE_LIMIT_MAX);
        return listOneField(spuDAO, spuDAO.getLwByPageSuccAuditSpuIds(lastSpuId, limit), SpuDO::getId);
    }

    @Override
    public Page<SpuDTO> querySpuPage(SpuQuery spuQuery) {
        Page<SpuDO> page = spuDAO.selectPage(page(spuQuery), spuDAO.getLw(spuQuery));
        return TransferUtils.transferPage(page, SpuRepositoryImpl::toDTO);
    }

    @Override
    public long countSpu(SpuQuery spuQuery) {
        return spuDAO.selectCount(spuDAO.getLw(spuQuery));
    }

    @Override
    public Map<SpuEnum.State, Long> stateCountMap(Long accountId) {
        QueryWrapper<SpuDO> wrapper = new QueryWrapper<>();
        wrapper.select("state", "COUNT(*) AS total")
                .eq("account_id", accountId)
                .groupBy("state");
        List<Map<String, Object>> rows = spuDAO.selectMaps(wrapper);
        Map<SpuEnum.State, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object stateValue = row.get("state");
            Object countValue = row.get("total");
            if (stateValue == null || countValue == null) {
                continue;
            }
            Integer stateCode = Integer.valueOf(stateValue.toString());
            SpuEnum.State state = Arrays.stream(SpuEnum.State.values())
                    .filter(item -> item.getCode().equals(stateCode))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("未知 SPU 状态: " + stateCode));
            result.put(state, Long.valueOf(countValue.toString()));
        }
        return result;
    }

    @Override
    public long countOnShelfSku(Long accountId) {
        if (accountId == null) {
            return 0L;
        }
        SpuQuery query = new SpuQuery();
        query.setAccountId(accountId);
        query.setState(SpuEnum.State.SALE);
        List<Long> spuIds = spuDAO.selectList(spuDAO.getLw(query)).stream()
                .map(SpuDO::getId)
                .filter(java.util.Objects::nonNull)
                .toList();
        if (CollUtil.isEmpty(spuIds)) {
            return 0L;
        }
        return skuDAO.selectCount(new LambdaQueryWrapper<SkuDO>().in(SkuDO::getSpuId, spuIds));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<T> spuList(SpuQuery spuQuery, Class<T> clazz) {
        List<SpuDO> spuDOList = spuDAO.selectList(spuDAO.getLw(spuQuery));
        // SpuDTO 需回填 JSON 属性列 (字段名不同, 通用同名拷贝会丢)
        if (SpuDTO.class == clazz) {
            return (List<T>) TransferUtils.transfers(spuDOList, SpuRepositoryImpl::toDTO);
        }
        return TransferUtils.transfers(spuDOList, clazz);
    }

    @Override
    public Long spuId(SpuEnum.ChannelType channelType, String outSpuId, PlatformTypeEnum platformType) {
        SpuQuery query = new SpuQuery();
        query.setChannelType(channelType);
        if (platformType == null || outSpuId == null || outSpuId.isBlank()) {
            return null;
        }
        query.setOutSpuId(outSpuId);
        query.setPlatformType(platformType);
        return getId(spuDAO, spuDAO.getLw(query));
    }

    @Override
    public int editStateById(SpuEnum.State state, List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return 0;
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(spuIdList);
        BaseLambdaQueryWrapper<SpuDO> wrapper = spuDAO.getLw(query);
        return spuDAO.update(null, wrapper.toUpdate().set(SpuDO::getState, state));
    }

    @Override
    public int markFirstListTime(List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return 0;
        }
        LambdaUpdateWrapper<SpuDO> wrapper = Wrappers.<SpuDO>lambdaUpdate()
                .in(SpuDO::getId, spuIdList)
                .isNull(SpuDO::getFirstListTime)
                .set(SpuDO::getFirstListTime, LocalDateTime.now());
        return spuDAO.update(null, wrapper);
    }

    @Override
    public Page<SkuDTO> querySkuPage(SkuQuery skuQuery) {
        Page<SkuDO> page = skuDAO.selectPage(page(skuQuery), skuDAO.getLw(skuQuery));
        return TransferUtils.transferPage(page, SkuDTO.class);
    }

    @Override
    public int skuUpdate(SkuDTO skuDTO) {
        return skuDAO.updateById(TransferUtils.transfer(skuDTO, SkuDO::new));
    }

    @Override
    public void skuListSave(List<SkuDTO> skuDTOList) {
        if (CollUtil.isEmpty(skuDTOList)) {
            return;
        }
        List<SkuDO> entityList = TransferUtils.transfers(skuDTOList, SkuDO.class);
        entityList.forEach(entity-> {
            if (Money.isNull(entity.getUnitPrice())) {
                entity.setUnitPrice(entity.getMarketPrice());
            }
        });
        skuDAO.insert(entityList);
    }

    @Override
    public void skuDeleteByQuery(SkuQuery skuDelete) {
        skuDAO.delete(skuDAO.getLw(skuDelete));
    }

    @Override
    public void deductStock(Long skuId, int quantity) {
        skuDAO.update(null, new BaseLambdaUpdateWrapper<>(SkuDO.class)
                .setDecrBy(SkuDO::getStock, quantity)
                .eq(SkuDO::getId, skuId));
    }

    @Override
    public void addStock(Long skuId, int quantity) {
        skuDAO.update(null, new BaseLambdaUpdateWrapper<>(SkuDO.class)
                .setIncrBy(SkuDO::getStock, quantity)
                .eq(SkuDO::getId, skuId));
    }

    @Override
    public SkuDTO findSkuById(Long skuId) {
        SkuDO skuDO = skuDAO.selectById(skuId);
        return skuDO == null ? null : TransferUtils.transfer(skuDO, SkuDTO.class);
    }

    @Override
    public List<SpuCategoryVO> countSpuByCategory(List<Long> categoryIdList) {
        if (CollUtil.isEmpty(categoryIdList)) {
            return List.of();
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setCategoryIdList(categoryIdList);
        spuQuery.addGroupField(SpuDO::getCategoryId);
        List<Map<String, Object>> mapList = spuDAO.selectMaps(spuDAO.getLw(spuQuery));
        BizCountMap countMap = new BizCountMap();
        countMap.addAll(mapList);

        return countMap.stream().map(it-> {
            SpuCategoryVO spuCategoryVO = new SpuCategoryVO();
            spuCategoryVO.setId(BizCountMap.getCount(it, 1));
            spuCategoryVO.setSpuNum(BizCountMap.getIntCount(it, 0));
            return spuCategoryVO;
        }).toList();
    }

    @Override
    public List<SpuDTO> listByFreightTemplateIds(Set<Long> templateIds, PlatformTypeEnum platformType) {
        if (templateIds == null || templateIds.isEmpty()) {
            return List.of();
        }
        return spuDAO.selectList(Wrappers.<SpuDO>lambdaQuery()
                .select(SpuDO::getFreightTemplateId, SpuDO::getOutSpuId)
                .eq(SpuDO::getChannelType, SpuEnum.ChannelType.OUT)
                .eq(SpuDO::getPlatformType, platformType)
                .in(SpuDO::getFreightTemplateId, templateIds)
                .isNotNull(SpuDO::getOutSpuId)).stream()
                .map(row -> TransferUtils.transfer(row, SpuDTO.class)).toList();
    }
}
