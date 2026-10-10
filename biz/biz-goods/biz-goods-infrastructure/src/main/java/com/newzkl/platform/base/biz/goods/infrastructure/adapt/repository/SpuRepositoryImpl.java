package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.dao.SpuAttributeDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.entity.SkuDO;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.entity.SpuAttributeDO;
import com.newzkl.platform.base.biz.goods.infrastructure.goods.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.assembler.SpuAttributeAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuAttributeDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuAttributeQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.rpc.model.order.OrderGoodsInfoVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.GoodsCountVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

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
 * <p>2026-09-15 存废审计 (slug 56 plans/03): 原 7 个 {@code UnsupportedOperationException} 桩
 * 已清零 —— {@code indexCount}/{@code queryOrderSkuInfoVOList}/{@code refreshSalePriceRate} 按
 * new-scm 口径实装; {@code editColumn}/{@code countByCondition}(${} 拼接注入面且无调用方)、
 * {@code resetSpuOrderCount}(目标统计列已随 schema 收敛下线)、{@code refreshSalePrice}(无调用方)
 * 四个方法连接口带实现删除, 模板留存 new-scm 同名类, 需要时按 R24 逐字迁回。</p>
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
    private final SpuAttributeDAO spuAttributeDAO;
    private final SpuAttributeAssembler spuAttributeAssembler;

    @Override
    public Long spuSave(SpuDTO spu) {
        SpuDO spuDO = TransferUtils.transfer(spu, SpuDO::new);
        spuDO.preInsert();
        spuDAO.insert(spuDO);
        return spuDO.getId();
    }

    @Override
    public void spuDelete(Long id) {
        spuDAO.deleteById(id);
    }

    @Override
    public SpuDTO detail(Long id) {
        SpuDO spuDO = spuDAO.selectById(id);
        return TransferUtils.transfer(spuDO, SpuDTO.class);
    }

    @Override
    public void spuUpdate(SpuDTO spu) {
        SpuDO spuDO = TransferUtils.transfer(spu, SpuDO::new);
        spuDO.preUpdate();
        spuDO.setExpand(mergeExpand(spu.getId(), spuDO.getExpand()));
        spuDAO.updateById(spuDO);
    }

    /**
     * 合并 expand
     *
     * <p>updateById 是整列覆盖, 局部更新 (如仅刷价格区间) 会把 expand 里未携带的
     * categoryName/brandName 等冗余字段冲掉, 故先取库中旧值再用新值的非空属性覆写</p>
     *
     * @param id     SPU 主键
     * @param expand 本次要写入的 expand, 无字段时为 null
     * @return 合并后的 expand, 无需写入时 null
     */
    private SpuExpandVO mergeExpand(Long id, SpuExpandVO expand) {
        if (expand == null || id == null) {
            return expand;
        }
        SpuDO old = spuDAO.selectById(id);
        if (old == null || old.getExpand() == null) {
            return expand;
        }
        SpuExpandVO merged = old.getExpand();
        TransferUtils.transfer(expand, merged, CopyOptions.create().setIgnoreNullValue(true));
        return merged;
    }

    @Override
    public void deleteByQuery(SpuQuery spuQuery) {
        spuDAO.delete(spuDAO.getLw(spuQuery));
    }

    @Override
    public SpuDTO detail(SpuQuery spuQuery) {
        return TransferUtils.transfer(getOne(spuDAO, spuDAO.getLw(spuQuery)), SpuDTO.class);
    }

    @Override
    public List<SpuDTO> listSelect(SpuQuery spuQuery) {
        return TransferUtils.transfers(spuDAO.selectList(spuDAO.getLw(spuQuery)), SpuDTO.class);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size) {
        int limit = size == null || size <= 0 ? PAGE_LIMIT_MAX : Math.min(size, PAGE_LIMIT_MAX);
        BaseLambdaQueryWrapper<SpuDO> wrapper = new BaseLambdaQueryWrapper<>(SpuDO.class);
        // 商品池口径: 只取审核通过的商品, 其余商品不会有向量点
        wrapper.notEmptyEq(SpuDO::getAuditState, AuditEnum.State.SUCCESS);
        // 游标按主键升序, 首页传 0
        wrapper.gt(SpuDO::getId, lastSpuId == null ? 0L : lastSpuId);
        wrapper.orderByAsc(SpuDO::getId);
        wrapper.last("limit " + limit);
        return listOneField(spuDAO, wrapper, SpuDO::getId);
    }

    @Override
    public Page<SpuDTO> querySpuPage(SpuQuery spuQuery) {
        Page<SpuDO> page = spuDAO.selectPage(page(spuQuery), spuDAO.getLw(spuQuery));
        return TransferUtils.transferPage(page, SpuDTO.class);
    }

    @Override
    public long countSpu(SpuQuery spuQuery) {
        return spuDAO.selectCount(spuDAO.getLw(spuQuery));
    }

    @Override
    public <T> List<T> spuList(SpuQuery spuQuery, Class<T> clazz) {
        return list(spuDAO, spuDAO.getLw(spuQuery), clazz);
    }

    @Override
    public Long spuId(SpuEnum.ChannelType channelType, String outSpuId) {
        return getId(spuDAO, new BaseLambdaQueryWrapper<SpuDO>()
                .notEmptyEq(SpuDO::getChannelType, channelType)
                .notEmptyEq(SpuDO::getOutSpuId, outSpuId));
    }

    @Override
    public int editStateById(SpuEnum.State state, List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return 0;
        }
        LambdaUpdateWrapper<SpuDO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(SpuDO::getState, state).in(SpuDO::getId, spuIdList);
        return spuDAO.update(null, wrapper);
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
    public void skuDeleteBySpuId(Long spuId) {
        if (spuId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "spuId 不能为空");
        }
        skuDAO.delete(new BaseLambdaQueryWrapper<SkuDO>().eq(SkuDO::getSpuId, spuId));
    }

    @Override
    public void spuAttributeListSave(List<SpuAttributeDTO> spuAttributeDTOList) {
        if (CollUtil.isEmpty(spuAttributeDTOList)) {
            return;
        }
        spuAttributeDAO.insert(TransferUtils.transfers(spuAttributeDTOList,
                dto -> TransferUtils.transfer(dto, SpuAttributeDO.class)));
    }

    @Override
    public void attributeDeleteByQuery(SpuAttributeQuery spuAttributeQuery) {
        spuAttributeDAO.delete(spuAttributeDAO.getLw(spuAttributeQuery));
    }

    @Override
    public void spuAttributeDeleteBySpuId(Long spuId) {
        if (spuId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "spuId 不能为空");
        }
        spuAttributeDAO.delete(
                new BaseLambdaQueryWrapper<SpuAttributeDO>().eq(SpuAttributeDO::getSpuId, spuId));
    }

    @Override
    public SpuAttributeVO spuAttributeById(Long spuAttributeId) {
        return spuAttributeAssembler.req2VO(
                TransferUtils.transfer(spuAttributeDAO.selectById(spuAttributeId), SpuAttributeDTO.class));
    }

    @Override
    public Page<SpuAttributeVO> querySpuAttributePage(SpuAttributeQuery spuAttributeQuery) {
        Page<SpuAttributeDO> page = spuAttributeDAO.selectPage(
                page(spuAttributeQuery), spuAttributeDAO.getLw(spuAttributeQuery));
        return TransferUtils.transferPage(page, attributeDO -> spuAttributeAssembler.req2VO(
                TransferUtils.transfer(attributeDO, SpuAttributeDTO.class)));
    }

    @Override
    public List<SpuAttributeVO> querySpuAttributeList(SpuAttributeQuery spuAttributeQuery) {
        return TransferUtils.transfers(
                spuAttributeDAO.selectList(spuAttributeDAO.getLw(spuAttributeQuery)),
                attributeDO -> spuAttributeAssembler.req2VO(
                        TransferUtils.transfer(attributeDO, SpuAttributeDTO.class)));
    }

    @Override
    public List<SpuCategoryVO> countSpuByCategory(List<Long> categoryIdList) {
        // 空集合直接短路: XML 用 foreach 拼 IN, 空 list 会生成 `IN ()` 语法错
        if (CollUtil.isEmpty(categoryIdList)) {
            return List.of();
        }
        return spuDAO.countSpuByCategory(categoryIdList);
    }

    @Override
    public GoodsCountVO goodsCountVO(Long supplierId) {
        return spuDAO.goodsCountVO(supplierId);
    }

    @Override
    public List<OrderGoodsInfoVO> queryOrderGoodsInfoVOList(List<GoodsVO> goods, Long channelId, Long storeId) {
        return skuDAO.queryOrderGoodsInfoVOList(goods, channelId, storeId);
    }

    @Override
    public OrderGoodsInfoVO queryOrderSkuInfoVOList(Long skuId) {
        // 接口为单 SKU 查询, DAO 为批量签名: 单元素列表适配取首条 (迁移自 new-scm 同名实现), 无命中返 null
        return CollUtil.getFirst(skuDAO.queryOrderSkuInfoVOList(Collections.singletonList(skuId)));
    }

}

