package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuReq;
import cn.hutool.core.bean.copier.CopyOptions;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.dto.SpuAttributeDiffRes;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuCategoryReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuPurchasePriceUpdateCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuStockDeductCommand;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuStateCountRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuUpdateRes;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.*;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * SPU领域服务实现类
 * 负责SPU相关的核心业务逻辑处理
 *
 * @author fang
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuDomainImpl implements SpuDomain {

    /**
     * 自动编码撞唯一索引后的最大保存次数
     */
    private static final int SPU_CODE_SAVE_RETRY_MAX = 3;

    /**
     * 平台可修改采购价的商品状态
     *
     * <p>仓库中、初始化商品尚未进入销售链路，不允许改采购价</p>
     */
    private static final Set<SpuEnum.State> PURCHASE_PRICE_EDITABLE_STATES =
            Set.of(SpuEnum.State.PLATFORM_DOWN, SpuEnum.State.SALE, SpuEnum.State.DOWN);

    private final SpuRepository spuRepository;
    private final SpuCategoryRepository spuCategoryRepository;
    private final BrandRepository brandRepository;
    private final EventApi eventApi;
    private final DistributionApi distributionApi;
    private final AccountBriefApi accountBriefApi;
    private final MaterialVideoApi materialVideoApi;
    private final DictApi dictApi;
    private final ThirdPartyGoodsRecordProcessor goodsProcessor;
    private final SpuAssembler spuAssembler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long spuPreSave(SpuDTO spuDTO) {
        boolean autoCode = StrUtil.isEmpty(spuDTO.getCode());
        // 构建并保存SKU
        List<SkuDTO> skuDTOList = buildSkuList(spuDTO);

        // 构建并保存SPU（包含统计信息）
        SpuDTO spu = buildSpu(spuDTO, true, skuDTOList);

        // 属性直接映射到 SPU（JSON 列）; 销售属性缺省时按 SKU 聚合
        spu.setSpuSaleAttributeList(resolveSaleAttributes(spuDTO.getSpuSaleAttributeList(), skuDTOList));
        spu.setSpuParamAttributeList(spuDTO.getSpuParamAttributeList());

        // 持久化
        Long spuId = saveSpuWithCodeRetry(spu, autoCode);

        // 设置SKU的spuId与编码
        bindSku(skuDTOList, spuId, spu.getCode());

        if (ObjectUtil.isNotEmpty(skuDTOList)) {
            spuRepository.skuListSave(skuDTOList);
        }

        log.info("[goods][spu] 商品预保存完成 spuId={} accountId={} skuCount={}",
                spuId, spu.getAccountId(), skuDTOList.size());
        return spuId;
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long spuCreate(SpuReq req) {
        SpuDTO spuDTO = TransferUtils.transfer(req, SpuDTO.class, null,
                CopyOptions.create().setIgnoreProperties("video", "img", "scrollImg", "detail"));
        spuDTO.setChannelType(SpuEnum.ChannelType.SELECTION);
        spuDTO.setSkuList(TransferUtils.transfers(req.getSkuList(), SkuDTO::new));
        PreparedMaterials videoMaterials = prepareSpuVideos(req.getAccountId(), req.getVideo());
        List<Long> videoMaterialIds = videoMaterials.materialIds();
        spuDTO.setVideo(videoMaterials.urls());
        spuDTO.setImg(req.getImg());
        PreparedMaterials scrollImgMaterials = prepareSpuImages(req.getAccountId(), req.getScrollImg());
        spuDTO.setScrollImg(scrollImgMaterials.urls());
        PreparedMaterials detailMaterials = prepareSpuImages(req.getAccountId(), req.getDetail());
        spuDTO.setDetail(detailMaterials.urls());
        // 构建并保存SKU
        List<SkuDTO> skuDTOList = buildSkuList(spuDTO);

        // 构建并保存SPU（包含统计信息）
        SpuDTO spu = buildSpu(spuDTO, false, skuDTOList);

        // 属性直接映射到 SPU（JSON 列）; 销售属性缺省时按 SKU 聚合
        spu.setSpuSaleAttributeList(resolveSaleAttributes(req.getSpuSaleAttributeList(), skuDTOList));
        spu.setSpuParamAttributeList(req.getSpuParamAttributeList());

        // 持久化
        Long spuId = saveSpuWithCodeRetry(spu, true);

        // 设置SKU的spuId与编码
        bindSku(skuDTOList, spuId, spu.getCode());

        if (ObjectUtil.isNotEmpty(skuDTOList)) {
            spuRepository.skuListSave(skuDTOList);
        }
        if (!videoMaterialIds.isEmpty()) {
            materialVideoApi.appendSpuVideoRelations(spu.getAccountId(), spuId, videoMaterialIds);
        }
        List<Long> allImageMaterialIds = new ArrayList<>();
        allImageMaterialIds.addAll(scrollImgMaterials.materialIds());
        allImageMaterialIds.addAll(detailMaterials.materialIds());
        if (!allImageMaterialIds.isEmpty()) {
            materialVideoApi.appendSpuImageRelations(spu.getAccountId(), spuId, allImageMaterialIds);
        }
        log.info("[goods][spu] 商品创建完成 spuId={} accountId={} skuCount={}",
                spuId, spu.getAccountId(), skuDTOList.size());
        return spuId;
    }

    /**
     * 保存 SPU; 自动生成编码撞唯一索引时重新生成并重试
     *
     * <p>MySQL 唯一键冲突只回滚当前语句, 事务仍可继续; 外部渠道自带编码不重生成。</p>
     *
     * @param spu      待保存 SPU
     * @param autoCode 编码是否由后端自动生成
     * @return SPU 主键
     */
    private Long saveSpuWithCodeRetry(SpuDTO spu, boolean autoCode) {
        for (int attempt = 1; ; attempt++) {
            try {
                return spuRepository.spuSave(spu);
            } catch (DuplicateKeyException e) {
                if (!autoCode || attempt >= SPU_CODE_SAVE_RETRY_MAX) {
                    throw e;
                }
                String conflictCode = spu.getCode();
                spu.setCode(BusinessCodeUtil.generate(BusinessType.SPU));
                log.warn("[goods][spu] 商品编码冲突, 重新生成 code={} retryCode={} attempt={}",
                        conflictCode, spu.getCode(), attempt);
            }
        }
    }

    /**
     * 判断金额是否有值 (非 java null 且非 Money NULL 语义)
     *
     * @param money 待判断金额
     * @return 有值 true
     */
    private boolean isPresent(Money money) {
        return money != null && !money.isNull();
    }

    /**
     * 取两金额较小者, 累积方为 null 时直接取当前值
     *
     * @param acc 累积较小值, 可为 null
     * @param cur 当前金额
     * @return 较小金额
     */
    private Money minMoney(Money acc, Money cur) {
        return acc == null ? cur : (cur.smallerThan(acc) ? cur : acc);
    }

    /**
     * 取两金额较大者, 累积方为 null 时直接取当前值
     *
     * @param acc 累积较大值, 可为 null
     * @param cur 当前金额
     * @return 较大金额
     */
    private Money maxMoney(Money acc, Money cur) {
        return acc == null ? cur : (cur.greaterThan(acc) ? cur : acc);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void spuPreUpdate(SpuDTO spuDTO) {
        SpuDTO spu = spuRepository.detail(spuDTO.getId());
        ThrowsException.isTrue(spu == null || !CollUtil.newArrayList(SpuEnum.State.STORE, SpuEnum.State.INIT).contains(spu.getState()), SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        // 仓库中商品直接编辑: 复用 spuUpdate 差异化更新, 不删主表重插, 保住 spuId/skuId 与已有关联数据
        SpuUpdateRes result = spuUpdate(spuDTO);
        log.info("[goods][spu] 商品编辑完成 spuId={} addSku={} deleteSku={} updateSku={}",
                spuDTO.getId(), result.getAddSkuIdList().size(), result.getDeleteSkuIdList().size(),
                result.getUpdateSkuIdList().size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncThirdPartyGoods(ThirdPartyGoodsSnapshotDTO snapshot) {
        if (snapshot == null || snapshot.getPlatformType() == null || StrUtil.isBlank(snapshot.getOutSpuId())
                || CollUtil.isEmpty(snapshot.getSkuList())) {
            return;
        }
        Long spuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, snapshot.getOutSpuId(), snapshot.getPlatformType());
        if (spuId == null) {
            log.warn("[goods][spu] 第三方商品同步查无 SPU outSpuId={}", snapshot.getOutSpuId());
            return;
        }
        SpuDTO spu = spuRepository.detail(spuId);
        if (spu == null) {
            log.warn("[goods][spu] 第三方商品同步查无详情 spuId={}", spuId);
            return;
        }
        applyThirdPartySnapshot(spu, snapshot);
    }

    private void applyThirdPartySnapshot(SpuDTO spu, ThirdPartyGoodsSnapshotDTO snapshot) {
        Long spuId = spu.getId();
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(spuId);
        List<SkuDTO> currentSkuList = spuRepository.skuVOList(skuQuery);
        List<SkuDTO> mergedSkuList = buildThirdPartySkuList(spu, currentSkuList, snapshot.getSkuList());
        applyThirdPartySpuFields(spu, snapshot, mergedSkuList);
        spu.setSkuList(mergedSkuList);
        spuUpdate(spu);
        updateThirdPartySaleAttributes(spuId, snapshot.getSkuList(), spu.getSpuParamAttributeList());
        distributionApi.refreshSnapshot(spuId);
        long inactiveCount = mergedSkuList.stream()
                .filter(sku -> sku.getExpand() != null && sku.getExpand().getSalesStatus() == PalletGoodsEnum.OutState.OFF_SHELF)
                .count();
        log.info("[goods][spu] 第三方商品数据同步完成 spuId={} outSpuId={} skuCount={} inactiveSkuCount={}",
                spuId, snapshot.getOutSpuId(), mergedSkuList.size(), inactiveCount);
    }

    /**
     * 合并第三方 SKU 快照与本地 SKU
     *
     * <p>按外部 SKU ID 对齐: 命中则保留平台采购价/建议销售价并覆盖第三方字段;
     * 未命中的本地 SKU 保留并置不可售, 不删除本地行</p>
     *
     * @param spu             本地商品
     * @param currentSkuList  本地 SKU 列表
     * @param snapshotSkuList 第三方 SKU 快照
     * @return 待落库 SKU 列表
     */
    private List<SkuDTO> buildThirdPartySkuList(SpuDTO spu, List<SkuDTO> currentSkuList,
                                                List<ThirdPartySkuSnapshotDTO> snapshotSkuList) {
        Map<String, SkuDTO> currentByOutSkuId = new HashMap<>();
        for (SkuDTO current : currentSkuList) {
            if (StrUtil.isNotBlank(current.getOutSkuId())) {
                currentByOutSkuId.put(current.getOutSkuId(), current);
            }
        }
        List<SkuDTO> mergedSkuList = new ArrayList<>();
        Set<String> incomingOutSkuIds = new HashSet<>();
        for (ThirdPartySkuSnapshotDTO snapshotSku : snapshotSkuList) {
            if (snapshotSku == null || StrUtil.isBlank(snapshotSku.getOutSkuId())
                    || !incomingOutSkuIds.add(snapshotSku.getOutSkuId())) {
                continue;
            }
            SkuDTO current = currentByOutSkuId.get(snapshotSku.getOutSkuId());
            SkuDTO sku = current == null ? newThirdPartySku(spu) : copySku(current);
            applyThirdPartySkuFields(sku, spu, snapshotSku);
            mergedSkuList.add(sku);
        }
        for (SkuDTO current : currentSkuList) {
            if (StrUtil.isNotBlank(current.getOutSkuId()) && incomingOutSkuIds.contains(current.getOutSkuId())) {
                continue;
            }
            // 无外部 SKU ID 的存量行同样保留并置不可售, 避免被 spuUpdate 删除
            SkuDTO sku = copySku(current);
            sku.getExpand().setSalesStatus(PalletGoodsEnum.OutState.OFF_SHELF);
            mergedSkuList.add(sku);
        }
        return mergedSkuList;
    }

    /**
     * 构建新增第三方 SKU
     */
    private SkuDTO newThirdPartySku(SpuDTO spu) {
        SkuDTO sku = new SkuDTO();
        sku.setSpuId(spu.getId());
        sku.setAccountId(spu.getAccountId());
        sku.setIdentity(spu.getIdentity() == null ? null : spu.getIdentity().name());
        sku.setExpand(new SkuExpandVO());
        return sku;
    }

    /**
     * 复制本地 SKU, 保留平台专属价格与身份字段
     */
    private SkuDTO copySku(SkuDTO source) {
        SkuDTO target = new SkuDTO();
        target.setId(source.getId());
        target.setCode(source.getCode());
        target.setName(source.getName());
        target.setImg(source.getImg());
        target.setMarketPrice(source.getMarketPrice());
        target.setSupplyPrice(source.getSupplyPrice());
        target.setSalePrice(source.getSalePrice());
        target.setUnitPrice(source.getUnitPrice());
        target.setSaleAttribute(source.getSaleAttribute());
        target.setSpuId(source.getSpuId());
        target.setOutSkuId(source.getOutSkuId());
        target.setItemCode(source.getItemCode());
        target.setFullName(source.getFullName());
        target.setBuyStartQty(source.getBuyStartQty());
        target.setAccountId(source.getAccountId());
        target.setIdentity(source.getIdentity());
        SkuExpandVO expand = new SkuExpandVO();
        if (source.getExpand() != null) {
            expand.setChannelType(source.getExpand().getChannelType());
            expand.setUnit(source.getExpand().getUnit());
            expand.setSalesStatus(source.getExpand().getSalesStatus());
        }
        target.setExpand(expand);
        return target;
    }

    /**
     * 覆盖第三方 SKU 字段, 并按选品渠道匹配价格与销售状态
     */
    private void applyThirdPartySkuFields(SkuDTO sku, SpuDTO spu, ThirdPartySkuSnapshotDTO snapshotSku) {
        sku.setOutSkuId(snapshotSku.getOutSkuId());
        if (StrUtil.isNotBlank(snapshotSku.getImg())) {
            sku.setImg(snapshotSku.getImg());
        }
        if (CollUtil.isNotEmpty(snapshotSku.getSaleAttributes())) {
            sku.setSaleAttribute(snapshotSku.getSaleAttributes());
            sku.setName(buildSkuName(spu.getName(), snapshotSku.getSaleAttributes()));
        }
        if (snapshotSku.getBuyStartQty() != null) {
            sku.setBuyStartQty(snapshotSku.getBuyStartQty());
        }
        SkuExpandVO expand = sku.getExpand() == null ? new SkuExpandVO() : sku.getExpand();
        sku.setExpand(expand);
        if (StrUtil.isNotBlank(snapshotSku.getUnit())) {
            expand.setUnit(snapshotSku.getUnit());
        }
        ThirdPartySkuChannelSnapshotDTO channel = resolveChannel(expand, snapshotSku);
        if (channel == null) {
            expand.setSalesStatus(PalletGoodsEnum.OutState.OFF_SHELF);
            log.warn("[goods][spu] 第三方商品渠道不匹配, SKU 置不可售 outSpuId={} outSkuId={} channelType={}",
                    spu.getOutSpuId(), snapshotSku.getOutSkuId(), expand.getChannelType());
            return;
        }
        if (isPresent(channel.getSupplyPrice())) {
            sku.setSupplyPrice(channel.getSupplyPrice());
        }
        if (isPresent(channel.getMarketPrice())) {
            sku.setMarketPrice(channel.getMarketPrice());
        }
        expand.setChannelType(channel.getChannelType());
        if (StrUtil.isNotBlank(channel.getItemCode())) {
            sku.setItemCode(channel.getItemCode());
        }
        if (channel.getMinBuyNum() != null) {
            sku.setBuyStartQty(channel.getMinBuyNum());
        }
        expand.setSalesStatus(channel.getSalesStatus());
        if (sku.getId() == null) {
            // 新增 SKU 平台尚未定价, 沿用选品默认口径, 上架门禁会阻止低于成本的商品
            sku.setSalePrice(sku.getSupplyPrice());
            sku.setUnitPrice(sku.getMarketPrice());
        }
    }

    /**
     * 匹配本地已记录的选品渠道; 唯一渠道直接使用, 多渠道无法命中返回 null
     */
    private ThirdPartySkuChannelSnapshotDTO resolveChannel(SkuExpandVO expand, ThirdPartySkuSnapshotDTO snapshotSku) {
        List<ThirdPartySkuChannelSnapshotDTO> channels = snapshotSku.getChannels();
        if (CollUtil.isEmpty(channels)) {
            return null;
        }
        String channelType = expand.getChannelType();
        if (StrUtil.isNotBlank(channelType)) {
            for (ThirdPartySkuChannelSnapshotDTO channel : channels) {
                if (channel != null && channelType.equals(channel.getChannelType())) {
                    return channel;
                }
            }
            return null;
        }
        return channels.size() == 1 ? channels.get(0) : null;
    }

    /**
     * 按规格属性拼接 SKU 名称
     */
    private String buildSkuName(String spuName, List<SkuSaleAttributeVO> saleAttributes) {
        if (CollUtil.isEmpty(saleAttributes)) {
            return spuName;
        }
        String values = saleAttributes.stream()
                .map(SkuSaleAttributeVO::getValue)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining("/"));
        return StrUtil.isBlank(values) ? spuName : spuName + "-" + values;
    }

    /**
     * 覆盖第三方商品展示字段, 不触碰平台分类/品牌/价格与扩展快照
     */
    private void applyThirdPartySpuFields(SpuDTO spu, ThirdPartyGoodsSnapshotDTO snapshot, List<SkuDTO> mergedSkuList) {
        if (StrUtil.isNotBlank(snapshot.getName())) {
            spu.setName(snapshot.getName());
        }
        if (StrUtil.isNotBlank(snapshot.getOriginalName())) {
            spu.setTitle(snapshot.getOriginalName());
        }
        if (CollUtil.isNotEmpty(snapshot.getImageList())) {
            spu.setImg(CollUtil.getFirst(snapshot.getImageList()));
            spu.setScrollImg(List.copyOf(snapshot.getImageList()));
        }
        if (StrUtil.isNotBlank(snapshot.getRichDesc())) {
            spu.setDetail(List.of(snapshot.getRichDesc()));
        }
        if (CollUtil.isNotEmpty(snapshot.getSellingPoints())) {
            spu.setSearchKey(CollUtil.join(snapshot.getSellingPoints(), ","));
        }
        if (snapshot.getOutState() != null) {
            spu.setOutState(snapshot.getOutState());
        }
        spu.setSpecType(mergedSkuList.size() > 1
                ? SpuEnum.SpecType.MULTIPLE.name() : SpuEnum.SpecType.SINGLE.name());
    }

    /**
     * 直接覆写商品销售属性
     *
     * <p>不走 spuUpdate 的属性差异处理, 避免把第三方规格变化误判为 SKU 删除或覆盖冲突</p>
     *
     * @param spuId           商品主键
     * @param snapshotSkuList 第三方 SKU 快照
     * @param paramAttributes 当前参数属性
     */
    private void updateThirdPartySaleAttributes(Long spuId, List<ThirdPartySkuSnapshotDTO> snapshotSkuList,
                                                List<SpuAttributeVO> paramAttributes) {
        List<SpuAttributeVO> saleAttributes = buildThirdPartySaleAttributes(snapshotSkuList);
        if (CollUtil.isEmpty(saleAttributes)) {
            return;
        }
        SpuDTO attributePatch = new SpuDTO();
        attributePatch.setId(spuId);
        attributePatch.setSpuSaleAttributeList(saleAttributes);
        attributePatch.setSpuParamAttributeList(paramAttributes);
        spuRepository.spuUpdate(attributePatch);
    }

    /**
     * 按第三方 SKU 规格属性聚合商品销售属性
     *
     * @param snapshotSkuList 第三方 SKU 快照
     * @return 商品销售属性
     */
    private List<SpuAttributeVO> buildThirdPartySaleAttributes(List<ThirdPartySkuSnapshotDTO> snapshotSkuList) {
        Map<String, Set<String>> attributeValueMap = new LinkedHashMap<>();
        for (ThirdPartySkuSnapshotDTO snapshotSku : snapshotSkuList) {
            if (snapshotSku == null || CollUtil.isEmpty(snapshotSku.getSaleAttributes())) {
                continue;
            }
            for (SkuSaleAttributeVO attribute : snapshotSku.getSaleAttributes()) {
                if (attribute == null || StrUtil.isBlank(attribute.getName())) {
                    continue;
                }
                attributeValueMap.computeIfAbsent(attribute.getName().trim(), key -> new LinkedHashSet<>())
                        .add(StrUtil.nullToEmpty(attribute.getValue()).trim());
            }
        }
        List<SpuAttributeVO> attributeList = new ArrayList<>(attributeValueMap.size());
        attributeValueMap.forEach((name, values) -> {
            SpuAttributeVO attribute = new SpuAttributeVO();
            attribute.setName(name);
            attribute.setValue(JSON.toJSONString(values));
            attributeList.add(attribute);
        });
        return attributeList;
    }

    @Override
    public SpuDTO detail(Long id) {
        return spuRepository.detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SpuUpdateRes spuUpdate(SpuDTO spuDTO) {
        log.info("待修改聚合信息: {}", JSONObject.toJSONString(spuDTO));

        SpuUpdateRes spuUpdateRes = new SpuUpdateRes();

        // 处理销售属性变更
        handleSpuAttributeChange(spuDTO, spuUpdateRes);

        // 处理参数属性
        updateAttributes(spuDTO);

        // 更新SKU信息
        updateSkuList(spuDTO, spuUpdateRes);

        // 有 SKU 增删改时按库内全量 SKU 重算 SPU 冗余价格区间;
        // 入参可能只带本次变更的子集(如规格新增/删除), 用子集算会漏掉未提交的 SKU
        List<SkuDTO> statisticsSkuList = spuDTO.getSkuList();
        if (CollUtil.isNotEmpty(spuUpdateRes.getAddSkuIdList())
                || CollUtil.isNotEmpty(spuUpdateRes.getDeleteSkuIdList())
                || CollUtil.isNotEmpty(spuUpdateRes.getUpdateSkuIdList())) {
            SkuQuery statisticsQuery = new SkuQuery();
            statisticsQuery.setSpuId(spuDTO.getId());
            statisticsSkuList = spuRepository.skuVOList(statisticsQuery);
        }
        calculateSpuStatistics(spuDTO, statisticsSkuList);

        // 分类/品牌变更时同步冗余名称
        fillCategoryAndBrandName(spuDTO);

        // 供应商名称快照同步 (用户裁决: 名称落 expand, 读侧直接回显)
        fillAccountNameSnapshot(spuDTO);

        // 更新SPU基本信息
        spuRepository.spuUpdate(spuDTO);

        // 发商品业务事件: 按 SKU 变更结果推断语义类型, 无 SKU 变更则视为 SPU 基础信息变更
        publishSpuUpdateEvent(spuDTO.getId(), spuUpdateRes);
        return spuUpdateRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void spuUpdate(SpuReq req) {
        // 准备视频素材并收集素材ID
        PreparedMaterials videoMaterials = prepareSpuVideos(req.getAccountId(), req.getVideo());
        List<Long> videoMaterialIds = videoMaterials.materialIds();

        // 准备轮播图/详情素材
        PreparedMaterials scrollImgMaterials = prepareSpuImages(req.getAccountId(), req.getScrollImg());
        PreparedMaterials detailMaterials = prepareSpuImages(req.getAccountId(), req.getDetail());

        // 转换为 SpuDTO
        SpuDTO spuDTO = TransferUtils.transfer(req, SpuDTO.class, null,
                CopyOptions.create().setIgnoreProperties("video", "img", "scrollImg", "detail"));
        spuDTO.setVideo(videoMaterials.urls());
        spuDTO.setImg(req.getImg());
        spuDTO.setScrollImg(scrollImgMaterials.urls());
        spuDTO.setDetail(detailMaterials.urls());
        spuDTO.setSkuList(TransferUtils.transfers(req.getSkuList(), SkuDTO::new));

        // 调用原有更新逻辑
        spuUpdate(spuDTO);

        // 更新素材关联
        if (!videoMaterialIds.isEmpty()) {
            materialVideoApi.appendSpuVideoRelations(req.getAccountId(), req.getId(), videoMaterialIds);
        }
        List<Long> allImageMaterialIds = new ArrayList<>();
        allImageMaterialIds.addAll(scrollImgMaterials.materialIds());
        allImageMaterialIds.addAll(detailMaterials.materialIds());
        if (!allImageMaterialIds.isEmpty()) {
            materialVideoApi.appendSpuImageRelations(req.getAccountId(), req.getId(), allImageMaterialIds);
        }

        log.info("[goods][spu] 商品更新完成 spuId={} accountId={} videoCount={} imageCount={}",
                req.getId(), req.getAccountId(), videoMaterialIds.size(), allImageMaterialIds.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendSpuVideos(Long accountId, Long spuId, List<MaterialInfo> video) {
        SpuDTO spu = spuRepository.detail(spuId);
        ThrowsException.isTrue(spu == null || !Objects.equals(accountId, spu.getAccountId()),
                BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        PreparedMaterials prepared = prepareSpuVideos(accountId, video);
        if (prepared.materialIds().isEmpty()) {
            return;
        }
        Map<Long, String> distinctVideos = new LinkedHashMap<>();
        for (int index = 0; index < prepared.materialIds().size(); index++) {
            distinctVideos.putIfAbsent(prepared.materialIds().get(index), prepared.urls().get(index));
        }
        Set<String> mergedUrls = new LinkedHashSet<>();
        if (spu.getVideo() != null) {
            mergedUrls.addAll(spu.getVideo());
        }
        mergedUrls.addAll(distinctVideos.values());
        SpuDTO patch = new SpuDTO();
        patch.setId(spuId);
        patch.setVideo(List.copyOf(mergedUrls));
        spuRepository.spuUpdate(patch);
        materialVideoApi.appendSpuVideoRelations(accountId, spuId, List.copyOf(distinctVideos.keySet()));
        log.info("[goods][spu] 商品视频追加绑定完成 spuId={} accountId={} videoCount={}",
                spuId, accountId, distinctVideos.size());
    }


    /**
     * 依 SPU 更新结果发布商品业务事件
     *
     * <p>删除有 SKU → 规格删除; 新增有 SKU → 规格新增; 更新有 SKU → 规格更新;
     * 三类均无 → SPU 基础信息变更。</p>
     *
     * <p>新增/删除会改变"在架 SKU 集合"的大小, 故只在 SPU 在架(SALE)时投递 add/delete:
     * 非在架 SPU 的 SKU 增删不进在架集合, 投出去会让下游计数虚高。非在架变更统一退化为
     * sku:edit 通知(BI 不消费该 tag), 保证工单审核等路径修改非在架 SPU 时下游仍能收到通知。</p>
     *
     * @param spuId SPU 主键
     * @param res SPU 更新结果, 含新增/更新/删除的 SKU 主键
     */
    private void publishSpuUpdateEvent(Long spuId, SpuUpdateRes res) {
        List<Long> deleteSkuIdList = res.getDeleteSkuIdList();
        List<Long> addSkuIdList = res.getAddSkuIdList();
        List<Long> updateSkuIdList = res.getUpdateSkuIdList();
        // 一次反查同时取"是否在架"与归属账号
        SpuDTO spu = spuRepository.detail(spuId);
        boolean onShelf = spu != null && SpuEnum.State.SALE == spu.getState();
        Long accountId = spu == null ? null : spu.getAccountId();
        if (onShelf) {
            if (CollUtil.isNotEmpty(deleteSkuIdList)) {
                eventApi.publishSkuDelete(spuId, accountId, deleteSkuIdList);
            }
            if (CollUtil.isNotEmpty(addSkuIdList)) {
                eventApi.publishSkuAdd(spuId, accountId, addSkuIdList);
            }
            if (CollUtil.isNotEmpty(updateSkuIdList)) {
                eventApi.publishSkuEdit(spuId, updateSkuIdList);
            }
        } else {
            // 非在架: add/delete 不发在架集合事件, 合并为 sku:edit 供下游感知主数据变更
            List<Long> changedSkuIdList = new ArrayList<>();
            changedSkuIdList.addAll(deleteSkuIdList);
            changedSkuIdList.addAll(addSkuIdList);
            changedSkuIdList.addAll(updateSkuIdList);
            if (CollUtil.isNotEmpty(changedSkuIdList)) {
                eventApi.publishSkuEdit(spuId, changedSkuIdList);
            }
        }
        if (CollUtil.isEmpty(deleteSkuIdList) && CollUtil.isEmpty(addSkuIdList)
                && CollUtil.isEmpty(updateSkuIdList)) {
            eventApi.publishSpuEdit(spuId);
        }
    }

    /**
     * 上下架后按 SPU 补发 SKU 进出"在架集合"的事件
     *
     * <p>上架时该 SPU 的 SKU 全部进入在架集合, 下架时全部移出; 逐 SPU 投递并带上 SKU 主键集合
     * 与归属账号, 订阅方只按个数增减即可, 不必回查商品域与 SPU 状态</p>
     *
     * @param spuIdList SPU 主键集合
     * @param onShelf   true 上架(投 SKU 新增事件) false 下架(投 SKU 删除事件)
     */
    private void publishSkuSaleStateEvent(List<Long> spuIdList, boolean onShelf) {
        Map<Long, Long> accountIdMap = spuAccountIdMap(spuIdList);
        for (Long spuId : spuIdList) {
            publishSkuCollectionEvent(spuId, accountIdMap.get(spuId), onShelf);
        }
    }

    /**
     * 按单个 SPU 投递"在架 SKU 集合进出"事件
     *
     * <p>上架投 SKU 新增、下架投 SKU 删除; 审核通过直接上架也走本方法(见 spuAuditSuccess)。
     * 归属账号缺失或该 SPU 无 SKU 时不投递</p>
     *
     * @param spuId     SPU 主键
     * @param accountId 归属供应商账号
     * @param onShelf   true 进入在架集合 false 移出在架集合
     */
    private void publishSkuCollectionEvent(Long spuId, Long accountId, boolean onShelf) {
        if (accountId == null) {
            log.warn("SPU 归属账号缺失, 不投递在架集合变更事件: spuId={}, onShelf={}", spuId, onShelf);
            return;
        }
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(spuId);
        List<SkuDTO> skuVOList = spuRepository.skuVOList(skuQuery);
        if (CollUtil.isEmpty(skuVOList)) {
            log.info("SPU 无 SKU, 不投递在架集合变更事件: spuId={}, onShelf={}", spuId, onShelf);
            return;
        }
        List<Long> skuIdList = skuVOList.stream().map(SkuDTO::getId).collect(Collectors.toList());
        if (onShelf) {
            eventApi.publishSkuAdd(spuId, accountId, skuIdList);
        } else {
            eventApi.publishSkuDelete(spuId, accountId, skuIdList);
        }
    }

    /**
     * 批量反查 SPU 归属账号(供应商)
     *
     * @param spuIdList SPU 主键集合
     * @return spuId → 归属账号, 查不到的键不存在
     */
    private Map<Long, Long> spuAccountIdMap(List<Long> spuIdList) {
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        List<SpuDTO> spuList = spuRepository.spuList(spuQuery, SpuDTO.class);
        if (CollUtil.isEmpty(spuList)) {
            return Collections.emptyMap();
        }
        return spuList.stream()
                .filter(it -> it.getId() != null && it.getAccountId() != null)
                .collect(Collectors.toMap(SpuDTO::getId, SpuDTO::getAccountId, (existing, replacement) -> existing));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void spuAuditSuccess(SpuVO spuCommand, Map<Long, String> skuSalePriceMap) {
        doSpuAuditSuccess(spuCommand, skuSalePriceMap, AuditEnum.State.SUCCESS);
    }

    /**
     * 审核通过公共流程
     *
     * @param spuCommand        供应商提交的商品
     * @param skuSalePriceMap   审核侧调整的 SKU 销售价
     * @param targetAuditState  目标审核态
     */
    private void doSpuAuditSuccess(SpuVO spuCommand, Map<Long, String> skuSalePriceMap,
                                   AuditEnum.State targetAuditState) {
        ThrowsException.isTrue(SpuEnum.ChannelType.OUT == spuCommand.getChannelType(),
                SpuErrorCode.THIRD_PARTY_AUDIT_NOT_SUPPORTED);
        // 解析平台改价: 命中项进待落库列表, 价格统计按全量 SKU (改后价优先) 取极值
        List<SkuDTO> skuUpdateList = new ArrayList<>();
        List<Money> salePriceList = new ArrayList<>();
        List<Money> supplyPriceList = new ArrayList<>();
        Money maxProfit = collectSkuPrices(spuCommand.getSkuList(), skuSalePriceMap,
                skuUpdateList, salePriceList, supplyPriceList);

        // 构建SPU更新对象并设置价格: 主表 salePrice 与 expand 区间同取全量 SKU 极值
        SpuDTO spu = buildSpuForAuditSuccess(spuCommand, salePriceList, supplyPriceList, maxProfit,
                targetAuditState);

        // 执行更新: CAS 仅待审核可流转, 重复通过在此被拦截 (不重复改价/发事件)
        // 同时清空上一次拒绝原因, 避免「拒绝后再次通过」仍携带旧驳回文案
        int rows = spuRepository.spuAuditStateEdit(spu, List.of(AuditEnum.State.AUDITING), true);
        ThrowsException.isTrue(rows == 0, SpuErrorCode.AUDIT_STATE);
        // 审核通过同时直接置 SALE 上架, 首次上架时间在此写入且只写一次
        spuRepository.markFirstListTime(List.of(spuCommand.getId()));

        // 平台改价落 SKU: 放在 CAS 之后, 未抢到审核态时不再改价
        skuUpdateList.forEach(spuRepository::skuUpdate);
        materialVideoApi.passSpuVideos(spuCommand.getId());

        Long accountId = spuCommand.getAccountId();
        // 审核通过: 待审核 -1
        eventApi.publishSpuAuditPass(spuCommand.getId(), accountId);
        // 审核通过同时置 state=SALE 直接上架(绕过 spuUp), 故在此补发 SKU 进入在架集合事件
        publishSkuCollectionEvent(spuCommand.getId(), accountId, true);

        // 平台改价时发 SKU 价格变更事件
        if (CollUtil.isNotEmpty(skuUpdateList)) {
            List<Long> priceSkuIdList = skuUpdateList.stream().map(SkuDTO::getId).collect(Collectors.toList());
            eventApi.publishSkuPrice(spuCommand.getId(), priceSkuIdList);
        }
        log.info("[goods][spu] 商品审核通过 spuId={} accountId={} auditState={} priceSkuCount={}",
                spuCommand.getId(), accountId, targetAuditState, skuUpdateList.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int spuUp(CommonEnum.YesOrNo enable, List<Long> spuIdList) {
        SpuEnum.State targetState;
        if (CommonEnum.YesOrNo.YES == enable) {
            targetState = SpuEnum.State.SALE;
        } else if (SecurityUtils.getClient() == AccountEnum.Client.ADMIN) {
            // 平台侧下架与供应商自行下架语义分离, 避免渠道商误判可售状态
            targetState = SpuEnum.State.PLATFORM_DOWN;
        } else {
            targetState = SpuEnum.State.DOWN;
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        List<SpuDTO> spuList = spuRepository.spuList(spuQuery, SpuDTO.class);
        for (SpuDTO spu : spuList) {
            if (CommonEnum.YesOrNo.YES == enable) {
                if (CollUtil.newArrayList(SpuEnum.State.DOWN, SpuEnum.State.PLATFORM_DOWN).contains(spu.getState())) {
                    continue;
                }
            } else {
                if (SpuEnum.State.SALE == spu.getState()) {
                    continue;
                }
            }
            ThrowsException.exception(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        if (CommonEnum.YesOrNo.YES == enable) {
            for (SpuDTO spu : spuList) {
                if (SpuEnum.ChannelType.OUT == spu.getChannelType()) {
                    refreshThirdPartyGoodsBeforeListing(spu);
                }
            }
        }
        int result = updateSpuState(spuIdList, targetState);
        if (CommonEnum.YesOrNo.YES == enable) {
            // 首次上架时间只写一次, 下架重上不重置
            spuRepository.markFirstListTime(spuIdList);
        }
        // 发上下架事件, 原状态未知传 null
        eventApi.publishSaleState(spuIdList, null, targetState.getCode());
        // 上下架即该 SPU 的 SKU 整体进出"在架集合", 补发 SKU 新增/删除事件供 BI 按数量增减
        publishSkuSaleStateEvent(spuIdList, SpuEnum.State.SALE == targetState);
        log.info("[goods][spu] 商品上下架完成 enable={} targetState={} spuCount={} affected={}",
                enable, targetState, spuIdList == null ? 0 : spuIdList.size(), result);
        return result;
    }

    /**
     * 外部商品上架前强刷最新数据并校验价格门槛
     *
     * <p>刷新失败、无有效 SKU 或任一 SKU 采购价不大于供货价时拒绝上架</p>
     *
     * @param spu 待上架的外部商品
     */
    @Transactional(rollbackFor = Exception.class)
    public void refreshThirdPartyGoodsBeforeListing(SpuDTO spu) {
        ThirdPartyGoodsSnapshotDTO snapshot = goodsProcessor.requireStrategy(spu.getPlatformType()).getProductById(spu.getOutSpuId());
        ThrowsException.isTrue(snapshot == null || !StrUtil.equals(spu.getOutSpuId(), snapshot.getOutSpuId())
                        || (spu.getPlatformType() != null && snapshot.getPlatformType() != spu.getPlatformType())
                        || CollUtil.isEmpty(snapshot.getSkuList()), SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        ThrowsException.isTrue(snapshot.getIsDelete() == CommonEnum.YesOrNo.YES,
                SpuErrorCode.THIRD_PARTY_GOODS_DELETED);
        ThrowsException.isTrue(snapshot.getOutState() != PalletGoodsEnum.OutState.ON_SHELF,
                SpuErrorCode.THIRD_PARTY_GOODS_OFF_SHELF);
        applyThirdPartySnapshot(spu, snapshot);
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(spu.getId());
        validateThirdPartyListingPrice(spuRepository.skuVOList(skuQuery));
    }

    /**
     * 校验可售 SKU 的采购价必须大于供货价
     *
     * @param skuList 商品全量 SKU
     */
    private void validateThirdPartyListingPrice(List<SkuDTO> skuList) {
        List<SkuDTO> availableSkuList = skuList.stream()
                .filter(sku -> sku.getExpand() == null || sku.getExpand().getSalesStatus() != PalletGoodsEnum.OutState.OFF_SHELF)
                .toList();
        ThrowsException.isTrue(CollUtil.isEmpty(availableSkuList), SpuErrorCode.NO_AVAILABLE_SKU);
        for (SkuDTO sku : availableSkuList) {
            ThrowsException.isTrue(!isPresent(sku.getSalePrice()) || !isPresent(sku.getSupplyPrice())
                            || !sku.getSalePrice().greaterThan(sku.getSupplyPrice()),
                    SpuErrorCode.PURCHASE_PRICE_NOT_GREATER_THAN_SUPPLY);
        }
    }

    @Override
    public List<SkuVO> skuVOList(SkuQuery skuQuery) {
        return TransferUtils.transfers(spuRepository.skuVOList(skuQuery), SkuVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void spuAuditFail(SpuVO spuVO, String lastRefuseReason) {
        // 状态修改: CAS 仅待审核可拒绝, 重复拒绝在此抛错, 不会重复退位
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuVO.getId());
        spuUpdate.setAuditState(AuditEnum.State.FAIL);
        spuUpdate.setLastRefuseReason(lastRefuseReason);
        int rows = spuRepository.spuAuditStateEdit(spuUpdate, List.of(AuditEnum.State.AUDITING), false);
        ThrowsException.isTrue(rows == 0, SpuErrorCode.AUDIT_STATE);
        // 审核拒绝: 待审核 -1
        eventApi.publishSpuAuditRefuse(spuVO.getId(), spuVO.getAccountId());
        log.info("[goods][spu] 商品审核拒绝 spuId={} accountId={}", spuVO.getId(), spuVO.getAccountId());
    }

    @Override
    public void spuSubmit(Long spuId) {
        SpuDTO existing = spuRepository.detail(spuId);
        ThrowsException.isTrue(existing != null && SpuEnum.ChannelType.OUT == existing.getChannelType(),
                SpuErrorCode.THIRD_PARTY_AUDIT_NOT_SUPPORTED);
        // 状态修改: CAS 仅未提交/已拒绝/已终止可进入待审核; 重复提交或已通过再次提交在此被拦截,
        // 否则调用方会重复扣减商品位
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuId);
        spuUpdate.setAuditState(AuditEnum.State.AUDITING);
        int rows = spuRepository.spuAuditStateEdit(spuUpdate,
                List.of(AuditEnum.State.CUSTOM, AuditEnum.State.FAIL, AuditEnum.State.STOP), false);
        ThrowsException.isTrue(rows == 0, SpuErrorCode.AUDIT_STATE);
    }

    @Override
    public void spuAuditStop(SpuVO spuVO) {
        // 状态修改: CAS 仅待审核可终止, 重复终止在此抛错, 不会重复退位
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuVO.getId());
        spuUpdate.setAuditState(AuditEnum.State.STOP);
        int rows = spuRepository.spuAuditStateEdit(spuUpdate, List.of(AuditEnum.State.AUDITING), false);
        ThrowsException.isTrue(rows == 0, SpuErrorCode.AUDIT_STATE);
        // 审核终止: 待审核 -1
        eventApi.publishSpuAuditStop(spuVO.getId(), spuVO.getAccountId());
        log.info("[goods][spu] 商品审核终止 spuId={} accountId={}", spuVO.getId(), spuVO.getAccountId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void spuDelete(List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return;
        }

        // 仅待提交(CUSTOM)可删: 已提交即占商品位/入审核流, 删除须先走终止/拒绝流程
        SpuQuery existQuery = new SpuQuery();
        existQuery.setIdList(spuIdList);
        List<SpuDTO> existList = spuRepository.spuList(existQuery, SpuDTO.class);
        boolean hasNonCustom = CollUtil.isNotEmpty(existList) && existList.stream()
                .anyMatch(it -> AuditEnum.State.CUSTOM != it.getAuditState());
        ThrowsException.isTrue(hasNonCustom, SpuErrorCode.AUDIT_STATE);

        // 删除SPU关联数据
        SpuQuery spuDelete = new SpuQuery();
        spuDelete.setIdList(spuIdList);
        spuRepository.deleteByQuery(spuDelete);

        // 删除SKU
        SkuQuery skuDelete = new SkuQuery();
        skuDelete.setSpuIdList(spuIdList);
        spuRepository.skuDeleteByQuery(skuDelete);

        // 属性已并入 SPU JSON 列, 删 SPU 时自动删除
        log.info("[goods][spu] 商品删除完成 spuCount={}", spuIdList.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseSellNum(List<SkuOrderMessageVO> skuOrderList) {
        if (CollUtil.isEmpty(skuOrderList)) {
            return;
        }
        // 按 SPU 聚合订单行, 同 SPU 多 SKU 只落一次累加
        Map<Long, Integer> deltaMap = new HashMap<>();
        for (SkuOrderMessageVO item : skuOrderList) {
            if (item == null || item.getSpuId() == null || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            deltaMap.merge(item.getSpuId(), item.getCount(), Integer::sum);
        }
        deltaMap.forEach(spuRepository::increaseSellNum);
        log.info("[goods][spu] 销量累加完成 itemCount={} spuCount={}", skuOrderList.size(), deltaMap.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchasePrice(SpuPurchasePriceUpdateCommand command) {
        ThrowsException.isTrue(command == null || command.getSpuId() == null,
                BaseErrorCode.PARAM, "spuId?");
        ThrowsException.isTrue(CollUtil.isEmpty(command.getSkuList()),
                BaseErrorCode.PARAM, "skuList?");

        SpuDTO spu = spuRepository.detail(command.getSpuId());
        ThrowsException.isTrue(spu == null
                        || SpuEnum.ChannelType.SELECTION != spu.getChannelType()
                        || !PURCHASE_PRICE_EDITABLE_STATES.contains(spu.getState()),
                SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);

        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(command.getSpuId());
        List<SkuDTO> skuList = spuRepository.skuVOList(skuQuery);
        ThrowsException.isTrue(CollUtil.isEmpty(skuList), SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        Map<Long, SkuDTO> skuMap = skuList.stream()
                .filter(sku -> sku.getId() != null)
                .collect(Collectors.toMap(SkuDTO::getId, sku -> sku, (left, right) -> left));

        Set<Long> submittedSkuIds = new HashSet<>();
        boolean priceUp = false;
        for (SpuPurchasePriceUpdateCommand.SkuPurchasePriceItem item : command.getSkuList()) {
            ThrowsException.isTrue(item == null || item.getSkuId() == null,
                    BaseErrorCode.PARAM, "SKU 不能为空");
            Money newSalePrice = item.getSalePrice();
            ThrowsException.isTrue(Money.isNull(newSalePrice),
                    BaseErrorCode.PARAM, "采购价不能为空");
            ThrowsException.isTrue(!submittedSkuIds.add(item.getSkuId()),
                    BaseErrorCode.PARAM, "SKU 不能重复提交");
            SkuDTO sku = skuMap.get(item.getSkuId());
            ThrowsException.isTrue(sku == null, BaseErrorCode.PARAM, "SKU 不属于当前商品");
            ThrowsException.isTrue(!newSalePrice.greaterThanZero(),
                    BaseErrorCode.PARAM, "采购价必须大于 0");
            ThrowsException.isTrue(Money.isNull(sku.getSupplyPrice()),
                    BaseErrorCode.PARAM, "SKU 供货价缺失，无法修改采购价");
            ThrowsException.isTrue(newSalePrice.smallerThan(sku.getSupplyPrice()),
                    BaseErrorCode.PARAM, "采购价不能低于供货价");
            // 覆盖前比较旧价: 任一 SKU 严格上涨即标记, 供铺货域决定是否联动下架
            if (!Money.isNull(sku.getSalePrice()) && newSalePrice.greaterThan(sku.getSalePrice())) {
                priceUp = true;
            }
            sku.setSalePrice(newSalePrice);
        }

        // 按全量 SKU 重算 SPU 冗余价格区间与 maxProfit; maxProfit 只算不落库
        calculateSpuStatistics(spu, skuList);

        SpuDTO priceUpdate = new SpuDTO();
        priceUpdate.setId(spu.getId());
        priceUpdate.setSalePrice(spu.getSalePrice());
        priceUpdate.setMaxProfit(spu.getMaxProfit());
        priceUpdate.setExpand(spu.getExpand());
        int effectRows = spuRepository.spuPurchasePriceEdit(priceUpdate);
        ThrowsException.isTrue(effectRows != 1, SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);

        for (SpuPurchasePriceUpdateCommand.SkuPurchasePriceItem item : command.getSkuList()) {
            SkuDTO skuUpdate = new SkuDTO();
            skuUpdate.setId(item.getSkuId());
            skuUpdate.setSalePrice(item.getSalePrice());
            ThrowsException.isTrue(spuRepository.skuUpdate(skuUpdate) != 1,
                    SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }

        // 与改价同事务登记价格事件; 铺货域消费后刷新快照并在采购价上涨时下架
        List<Long> changedSkuIdList = command.getSkuList().stream()
                .map(SpuPurchasePriceUpdateCommand.SkuPurchasePriceItem::getSkuId)
                .toList();
        eventApi.publishSkuPrice(spu.getId(), changedSkuIdList, priceUp);
        log.info("[goods][spu] 平台采购价修改完成 spuId={} skuCount={} priceUp={}",
                spu.getId(), command.getSkuList().size(), priceUp);
    }

    @Override
    public Page<SpuVO> querySpuPage(SpuQuery spuQuery) {
        Page<SpuVO> spuPage = TransferUtils.transferPage(spuRepository.querySpuPage(spuQuery), spuAssembler::req2VO);
        // 是否已关联短视频: 列表页一次批量查关联表, 同时回填数量与标记
        List<Long> spuIdList = spuPage.getRecords().stream()
                .map(SpuVO::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, Integer> videoCounts = spuIdList.isEmpty()
                ? Map.of() : materialVideoApi.spuVideoCounts(spuIdList);
        spuPage.getRecords().forEach(vo -> {
            int videoCount = videoCounts.getOrDefault(vo.getId(), 0);
            vo.setVideoCount(videoCount);
            vo.setUploadVideoFlag(videoCount > 0 ? 1 : 0);
        });
        if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            List<Long> goodsIdList = distributionApi.getDistributedGoodsIdList(SecurityUtils.getAccountId());
            spuPage.getRecords().forEach(marketAllSpuVO -> {
                marketAllSpuVO.setChoose(goodsIdList.contains(marketAllSpuVO.getId()));
            });
        }
        // 销量回填: 平台/供应商取存储值, 渠道商按店铺行汇总
        fillSaleNum(spuPage.getRecords());
        // SKU 回填: 列表页批量查 SKU, 供总库存计算与 SKU 数量展示
        fillSkuList(spuPage.getRecords(), spuIdList);
        // 供应商名称来自 expand.accountName 快照 (创建/修改时写入), 读侧无需再查账号

        return spuPage;
    }

    @Override
    public long countSpu(SpuQuery spuQuery) {
        ThrowsException.isTrue(spuQuery == null || CollUtil.isEmpty(spuQuery.getAccountIdList())
                || spuQuery.getAccountIdList().stream().anyMatch(java.util.Objects::isNull), BaseErrorCode.PARAM, "SPU 计数必须指定非空账号范围");
        return spuRepository.countSpu(spuQuery);
    }

    @Override
    public List<SpuStateCountRes> spuStateCounts(Long accountId) {
        ThrowsException.isTrue(accountId == null, BaseErrorCode.PARAM, "SPU 状态统计必须指定账号");
        Map<SpuEnum.State, Long> countMap = spuRepository.stateCountMap(accountId);
        return Arrays.stream(SpuEnum.State.values())
                .map(state -> {
                    SpuStateCountRes result = new SpuStateCountRes();
                    result.setState(state);
                    result.setCount(countMap.getOrDefault(state, 0L));
                    return result;
                })
                .toList();
    }

    /**
     * 回填商品销量
     *
     * <p>平台与供应商直接使用 {@code spu.sell_num} 存储值, 未初始化按 0 兜底;
     * 渠道商按本人店铺行的 {@code store_goods.sell_num} 汇总, 无铺货行按 0 兜底</p>
     *
     * @param records 当前页商品
     */
    private void fillSaleNum(List<SpuVO> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        if (SecurityUtils.getClient() != AccountEnum.Client.CHANNEL) {
            records.forEach(vo -> {
                if (vo.getSellNum() == null) {
                    vo.setSellNum(0);
                }
            });
            return;
        }
        List<Long> spuIds = records.stream()
                .map(SpuVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Integer> sellNumMap = CollUtil.isEmpty(spuIds)
                ? new HashMap<>()
                : distributionApi.channelSpuSellNum(SecurityUtils.getAccountId(), spuIds);
        if (sellNumMap == null) {
            sellNumMap = new HashMap<>();
        }
        Map<Long, Integer> finalSellNumMap = sellNumMap;
        records.forEach(vo -> {
            if (vo.getId() != null) {
                vo.setSellNum(finalSellNumMap.getOrDefault(vo.getId(), 0));
            }
        });
    }

    /**
     * 回填商品 SKU 列表
     *
     * <p>列表页按当前页 SPU 一次批量查 SKU, 供总库存计算与 SKU 数量展示; 无 SKU 的 SPU 置空列表</p>
     *
     * @param records   当前页商品
     * @param spuIdList 当前页 SPU 主键
     */
    private void fillSkuList(List<SpuVO> records, List<Long> spuIdList) {
        if (CollUtil.isEmpty(records) || CollUtil.isEmpty(spuIdList)) {
            return;
        }
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuIdList(spuIdList);
        List<SkuVO> skuList = TransferUtils.transfers(spuRepository.skuVOList(skuQuery), SkuVO.class);
        Map<Long, List<SkuVO>> skuMap = skuList.stream()
                .collect(Collectors.groupingBy(SkuVO::getSpuId));
        records.forEach(vo -> vo.setSkuList(skuMap.getOrDefault(vo.getId(), new ArrayList<>())));
    }

    /**
     * 写入供应商名称快照 (expand.accountName)
     *
     * @param spu 待落库 SPU (原地填充 expand)
     */
    private void fillAccountNameSnapshot(SpuDTO spu) {
        Long accountId = spu.getAccountId();
        if (accountId == null && spu.getId() != null) {
            SpuDTO current = spuRepository.detail(spu.getId());
            accountId = current == null ? null : current.getAccountId();
        }
        if (accountId == null) {
            return;
        }
        Map<Long, String> nameMap = accountBriefApi.accountNameByIds(List.of(accountId));
        String accountName = nameMap == null ? null : nameMap.get(accountId);
        if (StrUtil.isNotBlank(accountName)) {
            spu.getExpand().setAccountName(accountName);
        }
    }

    /**
     * 补虚拟销量快照 (expand.virtualSaleNum)
     *
     * @param spu 待落库 SPU (原地填充 expand)
     */
    private void fillVirtualSaleNum(SpuDTO spu) {
        if (spu.getExpand().getVirtualSaleNum() != null) {
            return;
        }
        spu.getExpand().setVirtualSaleNum(randomVirtualSaleNum());
    }

    /**
     * 生成虚拟销量
     *
     * <p>区间取字典 {@code ORDER_CONFIG} 的 {@code virtualSalesVolumeMin/Max},
     * 读取失败或缺省时回落 0~10000。</p>
     *
     * @return 虚拟销量
     */
    private int randomVirtualSaleNum() {
        int min = 0;
        int max = 10000;
        try {
            String configJson = dictApi.get(DictEnum.Key.ORDER_CONFIG.getCode());
            if (StrUtil.isNotBlank(configJson)) {
                OrderConfigVO config = JSON.parseObject(configJson, OrderConfigVO.class);
                if (config != null && config.getVirtualSalesVolumeMin() != null
                        && config.getVirtualSalesVolumeMax() != null
                        && config.getVirtualSalesVolumeMax() >= config.getVirtualSalesVolumeMin()) {
                    min = config.getVirtualSalesVolumeMin();
                    max = config.getVirtualSalesVolumeMax();
                }
            }
        } catch (Exception e) {
            log.warn("[goods][spu] 读取订单配置虚拟销量区间失败, 使用默认 0~10000: {}", e.getMessage());
        }
        return min == max ? min : RandomUtil.randomInt(min, max + 1);
    }

    @Override
    public Page<SpuAuditRes> spuAuditPage(SpuQuery spuQuery) {
        // 供应商名称不再实时查询: 创建/修改时已快照进 expand.accountName, 随 @JsonUnwrapped 平展下发
        return TransferUtils.transferPage(spuRepository.querySpuPage(spuQuery), SpuAuditRes.class);
    }

    @Override
    public SpuVO voByQuery(SpuQuery spuQuery) {
        return TransferUtils.transfer(spuRepository.detail(spuQuery), spuAssembler::req2VO);
    }

    @Override
    public List<SpuVO> listSelect(SpuQuery spuQuery) {
        return TransferUtils.transfers(spuRepository.listSelect(spuQuery), spuAssembler::req2VO);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size) {
        return spuRepository.pageSuccAuditSpuIds(lastSpuId, size);
    }

    /**
     * 解析平台改价并统计 SKU 价格
     *
     * <p>改价 map 命中的 SKU 进入待落库列表; 销售价/供货价统计与最大利润按全量 SKU 计算
     * (已改价取新价, 未改价取原价), 避免部分改价时 SPU 主表与区间只反映被改 SKU</p>
     *
     * @param skuList         SPU 全量 SKU
     * @param skuSalePriceMap 平台改价: skuId → 销售价(元)
     * @param skuUpdateList   出参: 待落库的改价 SKU
     * @param salePriceList   出参: 全量销售价
     * @param supplyPriceList 出参: 全量供货价
     * @return 全量最大利润(市场价 - 销售价), 无可计算项时为 null
     */
    private Money collectSkuPrices(List<SkuVO> skuList, Map<Long, String> skuSalePriceMap,
                                   List<SkuDTO> skuUpdateList,
                                   List<Money> salePriceList,
                                   List<Money> supplyPriceList) {
        Money maxProfit = null;
        for (SkuVO skuVO : skuList) {
            String amount = skuSalePriceMap.get(skuVO.getId());
            Money salePrice = amount == null ? skuVO.getSalePrice() : Money.of(amount);
            if (isPresent(salePrice)) {
                salePriceList.add(salePrice);
                if (isPresent(skuVO.getMarketPrice())) {
                    maxProfit = maxMoney(maxProfit, skuVO.getMarketPrice().subtract(salePrice));
                }
            }
            if (isPresent(skuVO.getSupplyPrice())) {
                supplyPriceList.add(skuVO.getSupplyPrice());
            }
            if (amount != null) {
                SkuDTO sku = new SkuDTO();
                sku.setId(skuVO.getId());
                sku.setSalePrice(salePrice);
                skuUpdateList.add(sku);
            }
        }
        return maxProfit;
    }

    /**
     * 构建审核通过时的SPU更新对象
     *
     * <p>主表 salePrice 与 expand 销售价区间同源: 均取全量 SKU 的最小/最大销售价;
     * expand 为整列覆盖写入, 先承接原快照再改区间, 避免分类/品牌/账号名等扩展信息被清空</p>
     *
     * @param spuCommand      供应商提交的 SPU (含原 expand 快照)
     * @param salePriceList   全量 SKU 销售价
     * @param supplyPriceList 全量 SKU 供货价
     * @param maxProfit       全量最大利润, 可为 null
     * @param targetAuditState 目标审核态
     * @return 待落库 SPU
     */
    private SpuDTO buildSpuForAuditSuccess(SpuVO spuCommand, List<Money> salePriceList,
                                           List<Money> supplyPriceList, Money maxProfit,
                                           AuditEnum.State targetAuditState) {
        SpuDTO spu = new SpuDTO();
        spu.setId(spuCommand.getId());
        spu.setState(SpuEnum.State.SALE);
        spu.setAuditState(targetAuditState);
        // 审核通过时间: GOODS_AUDIT 账期下该 SPU 的账单周期起点, 由结算侧快照到待结算订单行
        spu.setAuditPassTime(LocalDateTime.now());
        spu.setExpand(spuCommand.getExpand());
        spu.setMaxProfit(maxProfit);

        // 设置销售价格区间 (Money 无 Comparable, 遍历取极值); 主表冗余销售价与区间起点同源
        if (CollUtil.isNotEmpty(salePriceList)) {
            Money minSalePrice = CollUtil.min(salePriceList);
            Money maxSalePrice = CollUtil.max(salePriceList);
            spu.setSalePrice(minSalePrice);
            spu.getExpand().setSalePriceBegan(minSalePrice);
            spu.getExpand().setSalePriceEnd(maxSalePrice);
        }

        // 设置供货价格区间
        if (CollUtil.isNotEmpty(supplyPriceList)) {
            spu.getExpand().setSupplierPriceBegan(CollUtil.min(supplyPriceList));
            spu.getExpand().setSupplierPriceEnd(CollUtil.max(supplyPriceList));
        }

        return spu;
    }

    /**
     * 更新SPU状态（上架/下架）
     *
     * <p>下架联动门店铺货置平台下架态; 目标态为在售时反向恢复门店铺货
     * (仅平台下架态回下架态, 不替渠道商上架)</p>
     */
    private int updateSpuState(List<Long> spuIdList, SpuEnum.State targetState) {
        int result = spuRepository.editStateById(targetState, spuIdList);

        if (SpuEnum.State.SALE == targetState) {
            // 平台重新上架: 恢复门店铺货, 由渠道商自行上架
            distributionApi.up(spuIdList);
        } else {
            // 下架需下架选品
            distributionApi.down(spuIdList);
        }

        return result;
    }

    /**
     * 构建SKU列表
     */
    /**
     * 解析 SPU 销售属性 — 入参优先, 为空时按 SKU 销售属性聚合
     *
     * <p>SKU 侧每条属性是 name + 单值, 按属性名分组去重后, value 写 JSON 数组串,
     * 与前端提交及 {@code spu.sale_attribute} JSON 列约定一致 (同 HDH 同步口径)。
     * 例: 三个 SKU 颜色分别为 黑/白/黑 → {@code {"name":"颜色","value":"[\"黑\",\"白\"]"}}</p>
     *
     * @param inputList 提交的 SPU 销售属性, 可为 null
     * @param skuList   SKU 列表, 可为 null
     * @return 销售属性列表, 两处均无数据时返回空列表
     */
    private List<SpuAttributeVO> resolveSaleAttributes(List<SpuAttributeVO> inputList, List<SkuDTO> skuList) {
        if (CollUtil.isNotEmpty(inputList)) {
            return inputList;
        }
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptyList();
        }
        Map<String, Set<String>> nameValueMap = new LinkedHashMap<>();
        for (SkuDTO sku : skuList) {
            if (CollUtil.isEmpty(sku.getSaleAttribute())) {
                continue;
            }
            for (SkuSaleAttributeVO attribute : sku.getSaleAttribute()) {
                if (attribute == null || StrUtil.isBlank(attribute.getName())) {
                    continue;
                }
                nameValueMap.computeIfAbsent(attribute.getName().trim(), key -> new LinkedHashSet<>())
                        .add(StrUtil.nullToEmpty(attribute.getValue()).trim());
            }
        }
        List<SpuAttributeVO> result = new ArrayList<>();
        nameValueMap.forEach((name, values) -> {
            SpuAttributeVO attribute = new SpuAttributeVO();
            attribute.setName(name);
            attribute.setValue(JSON.toJSONString(values));
            result.add(attribute);
        });
        return result;
    }

    private List<SkuDTO> buildSkuList(SpuDTO spuDTO) {
        return TransferUtils.transfers(spuDTO.getSkuList(), SkuDTO::new, (c, v) -> {
            v.setSaleAttribute(TransferUtils.transfers(c.getSaleAttribute(), SkuSaleAttributeVO::new));
            // 设置默认SKU图片
            v.setImg(StrUtil.isNotEmpty(c.getImg()) ? c.getImg() : spuDTO.getImg());
            // 价格兜底: salePrice 空→supplyPrice; unitPrice 空→marketPrice
            if (v.getSalePrice() == null || v.getSalePrice().isNull()) {
                v.setSalePrice(v.getSupplyPrice());
            }
            if (v.getUnitPrice() == null || v.getUnitPrice().isNull()) {
                v.setUnitPrice(v.getMarketPrice());
            }
            // 起购数量默认 1
            if (v.getBuyStartQty() == null || v.getBuyStartQty() < 1) {
                v.setBuyStartQty(1);
            }
        });
    }

    /**
     * 构建SPU数据对象
     */
    private SpuDTO buildSpu(SpuDTO spuDTO, boolean isPreSave, List<SkuDTO> skuDTOList) {
        return TransferUtils.transfer(spuDTO, SpuDTO::new, (c, v) -> {
            // 设置ID
            if (!isPreSave && spuDTO.getRefresh() != Boolean.TRUE && spuDTO.getId() != null) {
                v.setId(spuDTO.getId());
            } else {
                v.setId(SnowflakeGenerator.getSnowflakeId());
            }

            // 设置审核状态
            v.setAuditState(AuditEnum.State.CUSTOM);

            // 真实销量为只读统计列, 创建时强制清空 (不采信入参)
            v.setSellNum(null);

            // 设置商品状态
            setSpuState(v, c, isPreSave);

            // 设置规格类型
            setSpecType(v, c);

            // 设置分类ID默认值
            if (v.getCategoryId() == null) {
                v.setCategoryId(0L);
            }

            // 编码后端强制生成, 不采信入参 (外部渠道商品已带编码时保留)
            if (StrUtil.isEmpty(c.getCode())) {
                v.setCode(BusinessCodeUtil.generate(BusinessType.SPU));
            }

            // 回填分类名/品牌名 (下沉 expand, 供列表与详情平展渲染)
            fillCategoryAndBrandName(v);

            // 供应商名称 / 虚拟销量快照 (用户裁决: 读侧直接回显 expand, 不再实时跨域查询)
            fillAccountNameSnapshot(v);
            fillVirtualSaleNum(v);

            // 计算并填充SKU统计信息
            calculateSpuStatistics(v, skuDTOList);
        });
    }

    /**
     * 回填分类名与品牌名
     *
     * @param spu 待回填的 SPU
     */
    private void fillCategoryAndBrandName(SpuDTO spu) {
        SpuCategoryVO category = spuCategoryRepository.category(spu.getCategoryId());
        if (category != null) {
            spu.getExpand().setCategoryName(category.getName());
        }
        BrandDTO brand = brandRepository.brandById(spu.getBrandId());
        if (brand != null) {
            spu.getExpand().setBrandName(brand.getName());
        }
    }

    /**
     * 绑定 SKU 的 spuId 与编码
     *
     * <p>skuCode = spuCode + "-" + 三位序号, 保证与所属 SPU 可视关联</p>
     *
     * @param skuDTOList SKU 列表
     * @param spuId      SPU 主键
     * @param spuCode    SPU 编码
     */
    private void bindSku(List<SkuDTO> skuDTOList, Long spuId, String spuCode) {
        for (int i = 0; i < skuDTOList.size(); i++) {
            SkuDTO skuDTO = skuDTOList.get(i);
            skuDTO.setSpuId(spuId);
            skuDTO.setCode(BusinessCodeUtil.generateArgs(BusinessType.SKU, spuCode, i + 1));
        }
    }

    /**
     * 设置SPU状态
     */
    private void setSpuState(SpuDTO spu, SpuDTO command, boolean isPreSave) {
        if (isPreSave) {
            spu.setState(SpuEnum.State.INIT);
        } else {
            SpuEnum.ChannelType channelType = command.getChannelType();
            if (SpuEnum.ChannelType.SELECTION == channelType) {
                spu.setState(SpuEnum.State.STORE);
            } else if (SpuEnum.ChannelType.OUT == channelType) {
                spu.setState(SpuEnum.State.DOWN);
            }
        }
    }

    /**
     * 设置规格类型
     */
    private void setSpecType(SpuDTO spu, SpuDTO command) {
        spu.setSpecType(command.getSkuList().size() > 1
                ? SpuEnum.SpecType.MULTIPLE.name()
                : SpuEnum.SpecType.SINGLE.name());
    }

    /**
     * 根据SKU列表计算SPU统计信息
     * 使用单次遍历收集所有统计数据，提升性能
     */
    private void calculateSpuStatistics(SpuDTO spu, List<SkuDTO> skuDTOList) {
        if (ObjectUtil.isEmpty(skuDTOList)) {
            return;
        }

        // 初始化统计变量
        Money minMarketPrice = null;
        Money maxMarketPrice = null;
        Money minSupplyPrice = null;
        Money maxSupplyPrice = null;
        Money minSalePrice = null;
        Money maxSalePrice = null;
        Money minUnitPrice = null;
        Money maxUnitPrice = null;
        Money maxProfit = null;

        // 单次遍历收集所有统计数据
        for (SkuDTO skuDTO : skuDTOList) {
            // 市场价统计
            if (isPresent(skuDTO.getMarketPrice())) {
                minMarketPrice = minMoney(minMarketPrice, skuDTO.getMarketPrice());
                maxMarketPrice = maxMoney(maxMarketPrice, skuDTO.getMarketPrice());
            }

            // 供应价统计
            if (isPresent(skuDTO.getSupplyPrice())) {
                minSupplyPrice = minMoney(minSupplyPrice, skuDTO.getSupplyPrice());
                maxSupplyPrice = maxMoney(maxSupplyPrice, skuDTO.getSupplyPrice());
            }

            // 销售价统计
            if (isPresent(skuDTO.getSalePrice())) {
                minSalePrice = minMoney(minSalePrice, skuDTO.getSalePrice());
                maxSalePrice = maxMoney(maxSalePrice, skuDTO.getSalePrice());
            }

            // 单价统计
            if (isPresent(skuDTO.getUnitPrice())) {
                minUnitPrice = minMoney(minUnitPrice, skuDTO.getUnitPrice());
                maxUnitPrice = maxMoney(maxUnitPrice, skuDTO.getUnitPrice());
            }

            // 计算最大利润（市场价 - 销售价）
            if (isPresent(skuDTO.getMarketPrice()) && isPresent(skuDTO.getSalePrice())) {
                Money profit = skuDTO.getMarketPrice().subtract(skuDTO.getSalePrice());
                maxProfit = maxMoney(maxProfit, profit);
            }

        }

        // 设置SPU统计信息
        spu.setMarketPrice(minMarketPrice);
        spu.getExpand().setMarketPriceBegan(minMarketPrice);
        spu.getExpand().setMarketPriceEnd(maxMarketPrice);

        spu.setSupplyPrice(minSupplyPrice);
        spu.getExpand().setSupplierPriceBegan(minSupplyPrice);
        spu.getExpand().setSupplierPriceEnd(maxSupplyPrice);

        spu.setSalePrice(minSalePrice);
        spu.getExpand().setSalePriceBegan(minSalePrice);
        spu.getExpand().setSalePriceEnd(maxSalePrice);

        spu.setUnitPrice(minUnitPrice);
        spu.getExpand().setUnitPriceBegan(minUnitPrice);
        spu.getExpand().setUnitPriceEnd(maxUnitPrice);
        spu.setMaxProfit(maxProfit);
    }

    /**
     * 处理SPU属性变更
     */
    private void handleSpuAttributeChange(SpuDTO spuDTO, SpuUpdateRes spuUpdateRes) {
        if (ObjectUtil.isEmpty(spuDTO.getSpuSaleAttributeList())) {
            return;
        }

        // 从当前 SPU 记录的 JSON 列读取旧销售属性
        SpuDTO oldSpu = spuRepository.detail(spuDTO.getId());
        List<SpuAttributeVO> oldSpuSaleAttributeList = oldSpu == null || oldSpu.getSpuSaleAttributeList() == null
                ? Collections.emptyList()
                : oldSpu.getSpuSaleAttributeList();

        SpuAttributeDiffRes diffRes = getSpuAttributeDiff(oldSpuSaleAttributeList, spuDTO.getSpuSaleAttributeList());

        switch (diffRes.getUpdateType()) {
            case 1:
                // SPU销售属性未修改
                break;
            case 2:
                // SPU销售属性值已修改
                handleAttributeValueChange(spuDTO.getId(), diffRes, spuUpdateRes);
                break;
            case 3:
                // SPU销售属性已修改，需要覆盖更新
                handleAttributeOverwrite(spuDTO);
                break;
            default:
                break;
        }
    }
    /**
     * 比较旧spu销售属性和 新spu销售属性的差异
     * @param oldSpuSaleAttributeList
     * @param newSpuSaleAttributeList
     * @return
     */
    private SpuAttributeDiffRes getSpuAttributeDiff(List<SpuAttributeVO> oldSpuSaleAttributeList, List<SpuAttributeVO> newSpuSaleAttributeList) {
        SpuAttributeDiffRes spuAttributeDiffRes = new SpuAttributeDiffRes();
        Map<String, Set<String>> oldSpuSaleAttributeMap = new HashMap<>();
        for (SpuAttributeVO spuAttributeVO : oldSpuSaleAttributeList) {
            Set<String> spuAttributeVOValue = new HashSet<>(JSON.parseArray(spuAttributeVO.getValue(), String.class));
            oldSpuSaleAttributeMap.put(spuAttributeVO.getName(), spuAttributeVOValue);
        }
        int existNum = 0;
        int notExistNum = 0;
        Map<String, Set<String>> addSpuSaleAttributeValue = new HashMap<>();
        Map<String, Set<String>> deleteSpuSaleAttributeValue = new HashMap<>();
        for (SpuAttributeVO spuAttribute : newSpuSaleAttributeList) {
            Set<String> oldValue = oldSpuSaleAttributeMap.get(spuAttribute.getName());
            if(oldValue != null){
                Set<String> newValue = new HashSet<>(JSON.parseArray(spuAttribute.getValue(), String.class));
                HashSet<String> addValue = new HashSet<>(newValue);
                addValue.removeAll(oldValue);
                if(!addValue.isEmpty()){
                    addSpuSaleAttributeValue.put(spuAttribute.getName(), addValue);
                }
                HashSet<String> deleteValue = new HashSet<>(oldValue);
                deleteValue.removeAll(newValue);
                if(!deleteValue.isEmpty()){
                    deleteSpuSaleAttributeValue.put(spuAttribute.getName(), deleteValue);
                }
                existNum++;
            }else{
                notExistNum++;
            }
        }
        Integer updateType = null;
        if(oldSpuSaleAttributeMap.size() != existNum || notExistNum != 0){
            updateType = 3;
        }else {
            if(addSpuSaleAttributeValue.isEmpty() && deleteSpuSaleAttributeValue.isEmpty()){
                updateType = 1;
            }else{
                updateType = 2;
            }
        }
        spuAttributeDiffRes.setUpdateType(updateType);
        spuAttributeDiffRes.setAddSpuSaleAttributeValue(addSpuSaleAttributeValue);
        spuAttributeDiffRes.setDeleteSpuSaleAttributeValue(deleteSpuSaleAttributeValue);
        return spuAttributeDiffRes;
    }

    /**
     * 处理属性值变更
     */
    private void handleAttributeValueChange(Long spuId, SpuAttributeDiffRes diffRes, SpuUpdateRes spuUpdateRes) {
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(spuId);
        List<SkuDTO> skuList = spuRepository.skuVOList(skuQuery);

        List<Long> deleteSkuIdList = getDeleteSkuIdList(skuList, diffRes.getDeleteSpuSaleAttributeValue());
        if (ObjectUtil.isNotEmpty(deleteSkuIdList)) {
            spuUpdateRes.getDeleteSkuIdList().addAll(deleteSkuIdList);
            SkuQuery deleteQuery = new SkuQuery();
            deleteQuery.setIdList(deleteSkuIdList);
            spuRepository.skuDeleteByQuery(deleteQuery);
        }
    }

    /**
     * 处理属性覆盖更新
     */
    private void handleAttributeOverwrite(SpuDTO spuDTO) {
        // 检查SKU是否都未携带ID
        for (SkuDTO sku : spuDTO.getSkuList()) {
            ThrowsException.isTrue(sku.getId() != null && sku.getId() != 0, BaseErrorCode.PARAM, "覆盖更新sku不能携带ID");
        }

        // 删除所有SKU
        SkuQuery deleteQuery = new SkuQuery();
        deleteQuery.setSpuId(spuDTO.getId());
        spuRepository.skuDeleteByQuery(deleteQuery);
    }

    /**
     * 根据sku列表, 待删除sp销售属性, 获取sku的ID
     *
     * <p>按 (属性名, 属性值) 逐对比对 SKU 的销售属性, 命中任一待删除项即整条 SKU 作废</p>
     *
     * @param skuList                     SKU 列表
     * @param deleteSpuSaleAttributeValue 待删除的销售属性: 属性名 → 属性值集合
     * @return 待删除的 SKU 主键列表
     */
    private List<Long> getDeleteSkuIdList(List<SkuDTO> skuList, Map<String, Set<String>> deleteSpuSaleAttributeValue) {
        List<Long> deleteSkuIdList = new ArrayList<>();
        for (SkuDTO skuDTO : skuList) {
            if (CollUtil.isEmpty(skuDTO.getSaleAttribute())) {
                continue;
            }
            boolean hit = skuDTO.getSaleAttribute().stream().anyMatch(attribute -> {
                Set<String> deleteValues = deleteSpuSaleAttributeValue.get(attribute.getName());
                return deleteValues != null && deleteValues.contains(attribute.getValue());
            });
            if (hit) {
                deleteSkuIdList.add(skuDTO.getId());
            }
        }
        return deleteSkuIdList;
    }

    /**
     * 更新属性（参数属性 + 销售属性）
     *
     * <p>null 语义: 字段为 null 表示不更新此字段, 空 List 表示清空</p>
     */
    private void updateAttributes(SpuDTO spuDTO) {
        // 两个都为空或都为 null，跳过
        if (spuDTO.getSpuParamAttributeList() == null && spuDTO.getSpuSaleAttributeList() == null) {
            return;
        }
        if (ObjectUtil.isEmpty(spuDTO.getSpuParamAttributeList())
                && ObjectUtil.isEmpty(spuDTO.getSpuSaleAttributeList())) {
            return;
        }

        SpuDTO updateSpu = new SpuDTO();
        updateSpu.setId(spuDTO.getId());

        // null 表示不改，空 List 表示清空
        if (spuDTO.getSpuParamAttributeList() != null) {
            updateSpu.setSpuParamAttributeList(spuDTO.getSpuParamAttributeList());
        }
        if (spuDTO.getSpuSaleAttributeList() != null) {
            updateSpu.setSpuSaleAttributeList(spuDTO.getSpuSaleAttributeList());
        }

        spuRepository.spuUpdate(updateSpu);
    }
    /**
     * 更新SKU列表
     *
     * <p>先查出该 SPU 现存 SKU, 前台回传的按 ID 覆盖、未回传的删除, 新增 SKU 的编码
     * 以现存最大序号为起点在内存中迭代生成</p>
     *
     * @param spuDTO       待更新 SPU (含前台 SKU 列表)
     * @param spuUpdateRes 更新结果, 回填新增/更新/删除的 SKU 主键
     */
    private void updateSkuList(SpuDTO spuDTO, SpuUpdateRes spuUpdateRes) {
        List<SkuDTO> skuDTOList = spuDTO.getSkuList();
        if (ObjectUtil.isEmpty(skuDTOList)) {
            return;
        }
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setSpuId(spuDTO.getId());
        List<SkuDTO> existSkuList = spuRepository.skuVOList(skuQuery);

        int nextSeq = maxSkuCodeSeq(existSkuList) + 1;
        Set<Long> retainIdList = new HashSet<>();
        for (SkuDTO sku : skuDTOList) {
            sku.setSpuId(spuDTO.getId());
            // 设置默认SKU图片
            if (StrUtil.isEmpty(sku.getImg())) {
                sku.setImg(spuDTO.getImg());
            }
            if (sku.getId() == null || sku.getId() == 0) {
                // 新增SKU
                sku.setId(SnowflakeGenerator.getSnowflakeId());
                sku.setCode(BusinessCodeUtil.generateArgs(BusinessType.SKU, spuDTO.getCode(), nextSeq++));
                spuRepository.skuSave(TransferUtils.transfer(sku, SkuDTO::new));
                spuUpdateRes.getAddSkuIdList().add(sku.getId());
            } else {
                // 更新SKU: 编码由后端持有, 不接受入参覆盖
                sku.setCode(null);
                spuRepository.skuUpdate(TransferUtils.transfer(sku, SkuDTO::new));
                spuUpdateRes.getUpdateSkuIdList().add(sku.getId());
            }
            retainIdList.add(sku.getId());
        }

        // 前台未回传的现存SKU视为删除
        List<Long> deleteIdList = existSkuList.stream()
                .map(SkuDTO::getId)
                .filter(id -> !retainIdList.contains(id))
                .collect(Collectors.toList());
        if (ObjectUtil.isNotEmpty(deleteIdList)) {
            SkuQuery deleteQuery = new SkuQuery();
            deleteQuery.setIdList(deleteIdList);
            spuRepository.skuDeleteByQuery(deleteQuery);
            spuUpdateRes.getDeleteSkuIdList().addAll(deleteIdList);
        }
    }

    /**
     * 取 SKU 编码中的最大序号后缀
     *
     * @param skuList 现存 SKU 列表
     * @return 最大序号, 无有效编码时返回 0
     */
    private int maxSkuCodeSeq(List<SkuDTO> skuList) {
        int maxSeq = 0;
        for (SkuDTO sku : skuList) {
            if (StrUtil.isEmpty(sku.getCode())) {
                continue;
            }
            maxSeq = Math.max(maxSeq, Convert.toInt(StrUtil.subAfter(sku.getCode(), "-", true), 0));
        }
        return maxSeq;
    }

    @Override
    public Long categorySave(SpuCategoryReq categoryReq) {
        //重复名称检查
        SpuCategoryQuery categoryQuery = new SpuCategoryQuery();
        categoryQuery.setPid(categoryReq.getPid());
        categoryQuery.setAccountId(categoryReq.getAccountId());
        categoryQuery.setName(categoryReq.getName());
        categoryQuery.setNotId(categoryReq.getId());

        Long count = spuCategoryRepository.categoryCount(categoryQuery);
        ThrowsException.isTrue(count > 0, BaseErrorCode.EXIST_DATA, "分类");

        if (categoryReq.getId() == null) {
            if (categoryReq.getAccountId() == null) {
                SpuCategoryQuery countQuery = new SpuCategoryQuery();
                countQuery.setAccountId(categoryReq.getAccountId());
                countQuery.setPid(categoryReq.getPid());
                countQuery.resetQueryList();
                List<Long> alreadyIdByPid = spuCategoryRepository.categoryPage(countQuery).getRecords()
                        .stream().map(SpuCategoryVO::getId).collect(Collectors.toList());
                ThrowsException.isTrue(alreadyIdByPid.size() > SysProperties.sameCategoryCount, BaseErrorCode.PARAM, StrUtil.format("同级分类数量不能超过{},请删除一些", SysProperties.sameCategoryCount));
                categoryReq.setId(BizUtil.nextCode(categoryReq.getPid(), alreadyIdByPid));
            }
            spuCategoryRepository.categorySave(categoryReq);
            return categoryReq.getId();
        } else {
            spuCategoryRepository.categoryEdit(categoryReq);
            return categoryReq.getId();
        }
    }

    @Override
    public void categoryDelete(List<Long> idList) {
        // 检查是否存在子分类，存在则告知用户先删除子分类
        SpuCategoryQuery childQuery = new SpuCategoryQuery();
        childQuery.setPidList(idList);
        Long childCount = spuCategoryRepository.categoryCount(childQuery);
        ThrowsException.isTrue(childCount > 0, BaseErrorCode.PARAM, "存在子分类，请先删除子分类");
        spuCategoryRepository.categoryDelete(idList);
    }

    @Override
    public List<SpuCategoryVO> categoryList(SpuCategoryQuery categoryQuery) {
        categoryQuery.resetQueryList();
        return spuCategoryRepository.categoryPage(categoryQuery).getRecords();
    }

    @Override
    public SpuCategoryVO category(Long id) {
        return spuCategoryRepository.category(id);
    }

    @Override
    public List<SpuCategoryVO> categoryTree(SpuCategoryQuery categoryQuery) {
        return BizUtil.listToTree(categoryList(categoryQuery));
    }

    @Override
    public List<Long> categoryIdListWithDescendants(Long categoryId) {
        return spuCategoryRepository.categoryIdListWithDescendants(categoryId);
    }

    @Override
    public List<SpuVO.VideoVO> videoList(Long spuId) {
        List<MaterialVideoDTO> videos = materialVideoApi.listSpuVideos(spuId);
        if (CollUtil.isEmpty(videos)) {
            return List.of();
        }
        return videos.stream().map(material -> {
            SpuVO.VideoVO video = new SpuVO.VideoVO();
            video.setId(material.getId());
            video.setSpuId(spuId);
            video.setPath(material.getUrl());
            video.setCoverPath(material.getCoverUrl());
            video.setDurationMs(material.getDurationMs());
            return video;
        }).toList();
    }

    @Override
    public void deductStock(List<SkuStockDeductCommand> items, String orderNo) {
        if (CollUtil.isEmpty(items)) {
            return;
        }
        for (SkuStockDeductCommand item : items) {
            try {
                spuRepository.deductStock(item.getSkuId(), item.getQuantity());
                eventApi.publishStockChange(item.getSkuId(), item.getSpuId(), -item.getQuantity(), orderNo);
                log.info("[goods][stock] 库存扣减成功 skuId={} qty={} orderNo={}",
                        item.getSkuId(), item.getQuantity(), orderNo);
            } catch (Exception e) {
                log.error("[goods][stock] 库存扣减失败 skuId={} qty={} orderNo={}",
                        item.getSkuId(), item.getQuantity(), orderNo, e);
            }
        }
    }

    @Override
    public void addStock(Long skuId, int quantity, Long operatorId) {
        SkuDTO sku = spuRepository.findSkuById(skuId);
        ThrowsException.isTrue(sku == null, BaseErrorCode.PARAM, "SKU 不存在");

        // 校验 SKU 归属当前供应商账号
        ThrowsException.isTrue(!operatorId.equals(sku.getAccountId()), BaseErrorCode.NO_AUTH, "无权操作他人商品库存");

        // 校验非三方货盘商品（三方商品 channelType 与 itemCode 不为空）
        SkuExpandVO expand = sku.getExpand();
        boolean isThirdParty = expand != null
                && StrUtil.isNotBlank(expand.getChannelType())
                && StrUtil.isNotBlank(sku.getItemCode());
        ThrowsException.isTrue(isThirdParty, BaseErrorCode.PARAM, "三方货盘商品库存由 API 同步，无需手动追加");

        // 追加库存：UPDATE sku SET stock = stock + quantity
        spuRepository.addStock(skuId, quantity);

        // 查 spuId 用于事件
        SpuDTO spu = spuRepository.detail(sku.getSpuId());
        Long spuId = spu != null ? spu.getId() : null;
        eventApi.publishStockChange(skuId, spuId, quantity, null);
        log.info("[goods][stock] 库存追加成功 skuId={} qty={} operatorId={}", skuId, quantity, operatorId);
    }

    /**
     * 预解析的素材集合
     *
     * @param materialIds 素材主键, 按展示顺序
     * @param urls        素材地址, 与 materialIds 同序
     */
    private record PreparedMaterials(List<Long> materialIds, List<String> urls) {

        /**
         * 空集合
         */
        static PreparedMaterials empty() {
            return new PreparedMaterials(List.of(), List.of());
        }
    }

    /**
     * 批量预解析视频素材并校验地址一致性
     *
     * @param accountId 当前账号 ID
     * @param materials 素材入参，可空
     * @return 预解析结果，保留原输入顺序与重复项
     */
    private PreparedMaterials prepareSpuVideos(Long accountId, List<MaterialInfo> materials) {
        if (CollUtil.isEmpty(materials)) {
            return PreparedMaterials.empty();
        }
        List<Long> materialIds = new ArrayList<>(materials.size());
        List<String> urls = new ArrayList<>(materials.size());
        Map<Long, String> resolvedUrls = new HashMap<>();
        for (MaterialInfo material : materials) {
            MaterialVideoDTO prepared = materialVideoApi.prepareSpuVideo(accountId, material);
            String previousUrl = resolvedUrls.putIfAbsent(prepared.getId(), prepared.getUrl());
            ThrowsException.isTrue(previousUrl != null && !previousUrl.equals(prepared.getUrl()),
                    BaseErrorCode.PARAM, "同一视频素材不能指定不同地址");
            materialIds.add(prepared.getId());
            urls.add(prepared.getUrl());
        }
        return new PreparedMaterials(materialIds, urls);
    }

    /**
     * 批量预解析图片素材并校验地址一致性
     *
     * <p>同一素材 ID 出现不同地址视为入参冲突; 返回素材主键与解析后地址, 供 SPU 字段落值与关系追加</p>
     *
     * @param accountId  当前账号 ID
     * @param materials  素材入参, 可空
     * @return 预解析结果, 入参为空时返回空集合
     */
    private PreparedMaterials prepareSpuImages(Long accountId, List<MaterialInfo> materials) {
        if (CollUtil.isEmpty(materials)) {
            return PreparedMaterials.empty();
        }
        List<Long> materialIds = new ArrayList<>(materials.size());
        List<String> urls = new ArrayList<>(materials.size());
        Map<Long, String> resolvedUrls = new HashMap<>();
        for (MaterialInfo material : materials) {
            MaterialVideoDTO prepared = materialVideoApi.prepareSpuImage(accountId, material);
            String previousUrl = resolvedUrls.putIfAbsent(prepared.getId(), prepared.getUrl());
            ThrowsException.isTrue(previousUrl != null && !previousUrl.equals(prepared.getUrl()),
                    BaseErrorCode.PARAM, "同一图片素材不能指定不同地址");
            materialIds.add(prepared.getId());
            urls.add(prepared.getUrl());
        }
        return new PreparedMaterials(materialIds, urls);
    }

}
