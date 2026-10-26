package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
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
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * SPU 仓储实现
 *
 * <p>补齐裸端口: {@code SpuRepository} 此前全仓无实现类, 注入方 (SpuDomainImpl /
 * SpuServiceImpl) 启动即 NoSuchBeanDefinitionException
 * 本类以 MyBatis-Plus {@code BaseMapper} 能力实现 CRUD / 分页 / 条件查询。</p>
 *
 * <p>枚举字段说明: {@code SpuDO} 的 state/deliverTimeType/auditState/type 为枚举, 而 VO 侧为 Integer。
 * Hutool 默认拷贝对 Integer↔Enum 走 ordinal 语义, 与本项目 {@code @EnumValue} 的 code 语义不一致
 * (如 {@code SpuEnum.State.SALE} code 为 2 而 ordinal 为 3), 故 DO → VO 不再直拷:
 * 先 {@code TransferUtils.transfer(do, XxxDTO.class)} 出 DTO (两侧枚举同类型, 引用直传),
 * 再由 model 层 MapStruct 装配器按 {@code getCode()} 落成 Integer。
 * 反向 DTO → DO 一律排除 {@code AUDIT_PROPS}: DTO 是 {@code @RequestBody} 绑定对象,
 * 审计字段须由 {@code MetaObjectHandler} 填充, 不接受客户端入参。</p>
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
     * DTO → DO: 属性列表落 JSON 列
     *
     * <p>模型侧字段名为 {@code spuSaleAttributeList}/{@code spuParamAttributeList},
     * 实体侧为 {@code saleAttribute}/{@code paramAttribute}, 同名拷贝接不上, 必须显式映射。
     * null 语义: null=不改(MP 不写 null 列), 空 List=清空</p>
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
    public Long spuId(SpuEnum.ChannelType channelType, String outSpuId) {
        SpuQuery query = new SpuQuery();
        query.setChannelType(channelType);
        query.setOutSpuId(outSpuId);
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
    public Page<SkuDTO> querySkuPage(SkuQuery skuQuery) {
        Page<SkuDO> page = skuDAO.selectPage(page(skuQuery), skuDAO.getLw(skuQuery));
        return TransferUtils.transferPage(page, SkuDTO.class);
    }

    @Override
    public void skuUpdate(SkuDTO skuDTO) {
        skuDAO.updateById(TransferUtils.transfer(skuDTO, SkuDO::new));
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

}
