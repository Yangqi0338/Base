package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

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
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuAttributeDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuAttributeQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.OutSpuEditCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuCategoryReq;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAttributeDiffRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuUpdateRes;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.*;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private final SpuRepository spuRepository;
    private final SpuCategoryRepository spuCategoryRepository;
    private final BrandRepository brandRepository;
    private final EventApi eventApi;
    private final DistributionApi distributionApi;
    private final AccountBriefApi accountBriefApi;
    private final MaterialVideoApi materialVideoApi;
    private final DictApi dictApi;

    /** 商品销量提供方(公共反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long spuPreSave(SpuDTO spuDTO) {
        // 构建并保存SKU
        List<SkuDTO> skuDTOList = buildSkuList(spuDTO);

        // 构建并保存SPU（包含统计信息）
        SpuDTO spu = buildSpu(spuDTO, true, skuDTOList);

        // 持久化
        Long spuId = spuRepository.spuSave(spu);

        // 设置SKU的spuId与编码
        bindSku(skuDTOList, spuId, spu.getCode());

        // 构建并保存属性
        List<SpuAttributeDTO> spuAttributeDTOList = buildSpuAttributeList(spuDTO, spuId);

        if (ObjectUtil.isNotEmpty(spuAttributeDTOList)) {
            spuRepository.spuAttributeListSave(spuAttributeDTOList);
        }
        if (ObjectUtil.isNotEmpty(skuDTOList)) {
            spuRepository.skuListSave(skuDTOList);
        }

        // 同步短视频绑定 (内容域裁决素材归属与唯一性)
        syncVideos(spuDTO, spuId);

        return spuId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long spuCreate(SpuDTO spuDTO) {
        // 构建并保存SKU
        List<SkuDTO> skuDTOList = buildSkuList(spuDTO);

        // 构建并保存SPU（包含统计信息）
        SpuDTO spu = buildSpu(spuDTO, false, skuDTOList);

        // 持久化
        Long spuId = spuRepository.spuSave(spu);

        // 设置SKU的spuId与编码
        bindSku(skuDTOList, spuId, spu.getCode());

        // 构建并保存属性
        List<SpuAttributeDTO> spuAttributeDTOList = buildSpuAttributeList(spuDTO, spuId);

        if (ObjectUtil.isNotEmpty(spuAttributeDTOList)) {
            spuRepository.spuAttributeListSave(spuAttributeDTOList);
        }
        if (ObjectUtil.isNotEmpty(skuDTOList)) {
            spuRepository.skuListSave(skuDTOList);
        }

        // 同步短视频绑定 (内容域裁决素材归属与唯一性)
        syncVideos(spuDTO, spuId);

        return spuId;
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
        if (spu == null || !CollUtil.newArrayList(SpuEnum.State.STORE, SpuEnum.State.INIT).contains(spu.getState())) {
            throw new PlatformException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        // 仓库中商品直接编辑: 复用 spuUpdate 差异化更新, 不删主表重插, 保住 spuId/skuId 与已有关联数据
        spuUpdate(spuDTO);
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

        // 根据SKU列表计算SPU统计信息
        calculateSpuStatistics(spuDTO, spuDTO.getSkuList());

        // 分类/品牌变更时同步冗余名称
        fillCategoryAndBrandName(spuDTO);

        // 供应商名称快照同步 (用户裁决: 名称落 expand, 读侧直接回显)
        fillAccountNameSnapshot(spuDTO);

        // 更新SPU基本信息
        spuRepository.spuUpdate(spuDTO);

        // 同步短视频绑定 (内容域裁决素材归属与唯一性)
        syncVideos(spuDTO, spuDTO.getId());

        // 发商品业务事件: 按 SKU 变更结果推断语义类型, 无 SKU 变更则视为 SPU 基础信息变更
        publishSpuUpdateEvent(spuDTO.getId(), spuUpdateRes);
        return spuUpdateRes;
    }

    /**
     * 依 SPU 更新结果发布商品业务事件
     *
     * <p>删除有 SKU → 规格删除; 新增有 SKU → 规格新增; 更新有 SKU → 规格更新;
     * 三类均无 → SPU 基础信息变更。三类动作各自独立 tag, 订阅方按 tag 区分动作语义
     * (新增与更新混投会让下游无法判断 SKU 数量增减)</p>
     *
     * <p>新增/删除会改变"在架 SKU 集合"的大小, 故只在 SPU 在架(SALE)时投递:
     * 非在架 SPU 的 SKU 增删不进在架集合, 投出去会让下游计数虚高；
     * 规格更新不改变数量, 不受本门控</p>
     *
     * <p>新增/删除事件随负载下发归属供应商账号, 订阅方按主体统计时不必再反查商品域</p>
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
        if (onShelf && CollUtil.isNotEmpty(deleteSkuIdList)) {
            eventApi.publishSkuDelete(spuId, accountId, deleteSkuIdList);
        }
        if (onShelf && CollUtil.isNotEmpty(addSkuIdList)) {
            eventApi.publishSkuAdd(spuId, accountId, addSkuIdList);
        }
        if (CollUtil.isNotEmpty(updateSkuIdList)) {
            eventApi.publishSkuEdit(spuId, updateSkuIdList);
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
        // 解析并更新SKU销售价
        List<SkuDTO> skuUpdateList = new ArrayList<>();
        List<Money> salePriceList = new ArrayList<>();
        List<Money> supplyPriceList = new ArrayList<>();

        parseAndCollectSkuPrices(spuCommand.getSkuList(), skuSalePriceMap,
                skuUpdateList, salePriceList, supplyPriceList);

        // 构建SPU更新对象并设置价格区间
        SpuDTO spu = buildSpuForAuditSuccess(spuCommand.getId(),
                skuUpdateList, salePriceList, supplyPriceList);

        // 执行更新: CAS 仅待审核可流转, 重复通过在此被拦截 (不重复改价/发事件)
        // 同时清空上一次拒绝原因, 避免「拒绝后再次通过」仍携带旧驳回文案
        int rows = spuRepository.spuAuditStateEdit(spu, List.of(AuditEnum.State.AUDITING), true);
        if (rows == 0) {
            throw new PlatformException(SpuErrorCode.AUDIT_STATE);
        }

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
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int spuUp(CommonEnum.YesOrNo enable, List<Long> spuIdList) {
        SpuEnum.State targetState;
        if (CommonEnum.YesOrNo.YES == enable) {
            targetState = SpuEnum.State.SALE;
        }else if (SecurityUtils.getClient() == AccountEnum.Client.ADMIN) {
            targetState = SpuEnum.State.PLATFORM_DOWN;
        }else {
            targetState = SpuEnum.State.DOWN;
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        List<SpuStateVO> stateList = spuRepository.spuList(spuQuery, SpuStateVO.class);
        for (SpuStateVO state : stateList) {
            if (CommonEnum.YesOrNo.YES == enable) {
                if (CollUtil.newArrayList(SpuEnum.State.DOWN, SpuEnum.State.PLATFORM_DOWN).contains(state.getState())) {
                    continue;
                }
            } else {
                if (SpuEnum.State.SALE == state.getState()) {
                    continue;
                }
            }
            throw new PlatformException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        int result = updateSpuState(spuIdList, targetState);
        // 发上下架事件, 原状态未知传 null
        eventApi.publishSaleState(spuIdList, null, targetState.getCode());
        // 上下架即该 SPU 的 SKU 整体进出"在架集合", 补发 SKU 新增/删除事件供 BI 按数量增减
        publishSkuSaleStateEvent(spuIdList, SpuEnum.State.SALE == targetState);
        return result;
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
        if (rows == 0) {
            throw new PlatformException(SpuErrorCode.AUDIT_STATE);
        }
        // 审核拒绝: 待审核 -1
        eventApi.publishSpuAuditRefuse(spuVO.getId(), spuVO.getAccountId());
    }

    @Override
    public void spuSubmit(Long spuId) {
        // 状态修改: CAS 仅未提交/已拒绝/已终止可进入待审核; 重复提交或已通过再次提交在此被拦截,
        // 否则调用方会重复扣减商品位
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuId);
        spuUpdate.setAuditState(AuditEnum.State.AUDITING);
        int rows = spuRepository.spuAuditStateEdit(spuUpdate,
                List.of(AuditEnum.State.CUSTOM, AuditEnum.State.FAIL, AuditEnum.State.STOP), false);
        if (rows == 0) {
            throw new PlatformException(SpuErrorCode.AUDIT_STATE);
        }
    }

    @Override
    public void spuAuditStop(SpuVO spuVO) {
        // 状态修改: CAS 仅待审核可终止, 重复终止在此抛错, 不会重复退位
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuVO.getId());
        spuUpdate.setAuditState(AuditEnum.State.STOP);
        int rows = spuRepository.spuAuditStateEdit(spuUpdate, List.of(AuditEnum.State.AUDITING), false);
        if (rows == 0) {
            throw new PlatformException(SpuErrorCode.AUDIT_STATE);
        }
        // 审核终止: 待审核 -1
        eventApi.publishSpuAuditStop(spuVO.getId(), spuVO.getAccountId());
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
        if (hasNonCustom) {
            throw new PlatformException(SpuErrorCode.AUDIT_STATE);
        }

        // 删除SPU关联数据
        SpuQuery spuDelete = new SpuQuery();
        spuDelete.setIdList(spuIdList);
        spuRepository.deleteByQuery(spuDelete);

        // 删除SKU
        SkuQuery skuDelete = new SkuQuery();
        skuDelete.setSpuIdList(spuIdList);
        spuRepository.skuDeleteByQuery(skuDelete);

        // 删除属性
        SpuAttributeQuery spuAttributeQuery = new SpuAttributeQuery();
        spuAttributeQuery.setSpuIdList(spuIdList);
        spuRepository.attributeDeleteByQuery(spuAttributeQuery);
    }

    @Override
    public void outSpuEdit(OutSpuEditCommand outSpuEditCommand) {
        // 组装SPU修改参数
        SpuDTO spuUpdate = buildSpuUpdateCommand(outSpuEditCommand);

        // 组装SKU修改参数
        Map<Long, SkuDTO> skuUpdateMap = buildSkuUpdateMap(outSpuEditCommand);
        spuUpdate.setSkuList(CollUtil.newArrayList(skuUpdateMap.values()));

        // 执行修改
        spuRepository.spuUpdate(spuUpdate);
    }

    @Override
    public Page<SpuVO> querySpuPage(SpuQuery spuQuery) {
        Page<SpuVO> spuPage = TransferUtils.transferPage(spuRepository.querySpuPage(spuQuery), SpuVO.class);
        // 是否已关联短视频: 列表页仅需标记, 一次批量查关联表
        List<Long> spuIdList = spuPage.getRecords().stream()
                .map(SpuVO::getId)
                .filter(Objects::nonNull)
                .toList();
        Set<Long> spuIdsWithVideos = new HashSet<>(materialVideoApi.spuIdsWithVideos(spuIdList));
        spuPage.getRecords().forEach(vo ->
                vo.setUploadVideoFlag(spuIdsWithVideos.contains(vo.getId()) ? 1 : 0));
        if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            List<Long> goodsIdList = distributionApi.getDistributedGoodsIdList(SecurityUtils.getAccountId());
            spuPage.getRecords().forEach(marketAllSpuVO -> {
                marketAllSpuVO.setChoose(goodsIdList.contains(marketAllSpuVO.getId()));
            });
        }
        // 真实销量回填
        fillSaleNum(spuPage.getRecords());
        // 供应商名称来自 expand.accountName 快照 (创建/修改时写入), 读侧无需再查账号

        return spuPage;
    }

    @Override
    public long countSpu(SpuQuery spuQuery) {
        if (spuQuery == null || CollUtil.isEmpty(spuQuery.getAccountIdList())
                || spuQuery.getAccountIdList().stream().anyMatch(java.util.Objects::isNull)) {
            throw new PlatformException(BaseErrorCode.PARAM, "SPU 计数必须指定非空账号范围");
        }
        return spuRepository.countSpu(spuQuery);
    }

    /**
     * 回填商品真实销量
     *
     * <p>口径按当前身份取: 渠道商看自己铺货商品的销量, 平台与供应商看商品的全平台销量(SPU 归属唯一供应商, 两者等价)。
     * 销量事实由外部能力模块承载, 未装配实现或取数异常时保持原值(不伪装成 0), 只有确实无成交才落 0</p>
     *
     * @param records 当前页商品
     */
    private void fillSaleNum(List<SpuVO> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        GoodsSalesProvider provider = goodsSalesProvider.getIfAvailable();
        if (provider == null) {
            log.warn("[goods][spu] 商品销量提供方未装配, 跳过商品销量回填");
            return;
        }
        List<Long> spuIds = records.stream()
                .map(SpuVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        Map<Long, Integer> sellNumMap;
        try {
            sellNumMap = SecurityUtils.getClient() == AccountEnum.Client.CHANNEL
                    ? provider.queryChannelGoodsSales(SecurityUtils.getAccountId(), spuIds)
                    : provider.queryGoodsSales(spuIds);
        } catch (Exception e) {
            log.error("[goods][spu] 商品销量取数失败, 保持原值: spuCount={}", spuIds.size(), e);
            return;
        }
        if (sellNumMap == null) {
            return;
        }
        records.forEach(vo -> {
            if (vo.getId() != null) {
                int sellNum = sellNumMap.getOrDefault(vo.getId(), 0);
                vo.setSellNum(sellNum);
                // 对外展示总销量 = 真实销量 + 虚拟销量 (虚拟销量落 expand JSON 快照)
                vo.setSaleNum(sellNum + virtualSaleNumOf(vo));
            }
        });
    }

    /**
     * 取虚拟销量 (expand JSON 快照, 缺省 0)
     *
     * @param vo 商品视图
     * @return 虚拟销量, 无则 0
     */
    private int virtualSaleNumOf(SpuVO vo) {
        Integer virtual = vo.getExpand() == null ? null : vo.getExpand().getVirtualSaleNum();
        return virtual == null ? 0 : virtual;
    }

    /**
     * 写入供应商名称快照 (expand.accountName)
     *
     * <p>用户裁决: 名称改为创建/修改时快照, 读侧直接回显, 不再实时跨域查询。
     * 账号 ID 优先取 DTO, 修改场景 DTO 未带时回查库; 账号无命中 / 名称空时保持原值。</p>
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
     * <p>创建时未显式传值时, 按订单配置区间随机生成 (旧 new-scm 口径); 修改时仅在传入时覆盖。</p>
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
    public Page<SkuVO> querySkuPage(SkuQuery skuQuery) {
        return TransferUtils.transferPage(spuRepository.querySkuPage(skuQuery), SkuVO.class);
    }

    @Override
    public SpuVO voByQuery(SpuQuery spuQuery) {
        return TransferUtils.transfer(spuRepository.detail(spuQuery), SpuVO.class);
    }

    @Override
    public List<SpuAttributeVO> querySpuAttributeList(SpuAttributeQuery spuAttributeQuery) {
        return spuRepository.querySpuAttributeList(spuAttributeQuery);
    }

    @Override
    public List<SpuVO> listSelect(SpuQuery spuQuery) {
        return TransferUtils.transfers(spuRepository.listSelect(spuQuery), SpuVO.class);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size) {
        return spuRepository.pageSuccAuditSpuIds(lastSpuId, size);
    }

    /**
     * 解析并收集SKU价格信息
     */
    private void parseAndCollectSkuPrices(List<SkuVO> skuList, Map<Long, String> skuSalePriceMap,
                                          List<SkuDTO> skuUpdateList,
                                         List<Money> salePriceList,
                                         List<Money> supplyPriceList) {



        for (SkuVO skuVO : skuList) {
            String amount = skuSalePriceMap.get(skuVO.getId());
            if (amount != null) {
                Money salePrice = Money.of(amount);
                SkuDTO sku = new SkuDTO();
                sku.setId(skuVO.getId());
                sku.setSalePrice(salePrice);
                skuUpdateList.add(sku);

                // 统计价格
                salePriceList.add(salePrice);
                if (isPresent(skuVO.getSupplyPrice())) {
                    supplyPriceList.add(skuVO.getSupplyPrice());
                }
            }
        }
    }

    /**
     * 构建审核通过时的SPU更新对象
     */
    private SpuDTO buildSpuForAuditSuccess(Long spuId, List<SkuDTO> skuList,
                                           List<Money> salePriceList,
                                           List<Money> supplyPriceList) {
        SpuDTO spu = new SpuDTO();
        spu.setId(spuId);
        spu.setState(SpuEnum.State.SALE);
        spu.setAuditState(AuditEnum.State.SUCCESS);
        spu.setSkuList(skuList);

        // 设置销售价格区间 (Money 无 Comparable, 遍历取极值)
        if (ObjectUtil.isNotEmpty(salePriceList)) {
            spu.getExpand().setSalePriceBegan(CollUtil.min(salePriceList));
            spu.getExpand().setSalePriceEnd(CollUtil.max(salePriceList));
        }

        // 设置供货价格区间
        if (ObjectUtil.isNotEmpty(supplyPriceList)) {
            spu.getExpand().setSupplierPriceBegan(CollUtil.min(supplyPriceList));
            spu.getExpand().setSupplierPriceEnd(CollUtil.max(supplyPriceList));
        }

        return spu;
    }

    /**
     * 更新SPU状态（上架/下架）
     */
    private int updateSpuState(List<Long> spuIdList, SpuEnum.State targetState) {
        int result = spuRepository.editStateById(targetState, spuIdList);

        // 下架需下架选品
        if (SpuEnum.State.SALE != targetState) {
            distributionApi.down(spuIdList);
        }

        return result;
    }

    /**
     * 构建SPU更新命令对象
     */
    private SpuDTO buildSpuUpdateCommand(OutSpuEditCommand outSpuEditCommand) {
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(outSpuEditCommand.getSpuId());
        spuUpdate.setCategoryId(outSpuEditCommand.getCategoryId());

        spuUpdate.getExpand().setCategoryName(outSpuEditCommand.getCategoryName());

        spuUpdate.setBrandId(outSpuEditCommand.getBrandId());

        spuUpdate.getExpand().setBrandName(outSpuEditCommand.getBrandName());

        spuUpdate.setAuditState(AuditEnum.State.SUCCESS);
        spuUpdate.setState(SpuEnum.State.DOWN);
        return spuUpdate;
    }

    /**
     * 构建SKU更新映射
     */
    private Map<Long, SkuDTO> buildSkuUpdateMap(OutSpuEditCommand outSpuEditCommand) {
        Map<Long, SkuDTO> skuUpdateMap = new HashMap<>();

        // 处理销售价 (Command 入参为分 Integer, 显式 Money.of(分) 升为值对象)
        Map<Long, Integer> skuSalePrice = outSpuEditCommand.getSkuSalePrice();
        if (skuSalePrice != null) {
            skuSalePrice.forEach((skuId, salePrice) -> {
                if (salePrice != null) {
                    SkuDTO skuDTO = skuUpdateMap.computeIfAbsent(skuId, k -> new SkuDTO());
                    skuDTO.setId(skuId);
                    skuDTO.setSalePrice(Money.of(salePrice));
                }
            });
        }

        // 处理零售价 (Command 入参为分 Integer, 显式 Money.of(分) 升为值对象)
        Map<Long, Integer> skuUnitPrice = outSpuEditCommand.getSkuUnitPrice();
        if (skuUnitPrice != null) {
            skuUnitPrice.forEach((skuId, unitPrice) -> {
                if (unitPrice != null) {
                    SkuDTO skuDTO = skuUpdateMap.computeIfAbsent(skuId, k -> new SkuDTO());
                    skuDTO.setId(skuId);
                    skuDTO.setUnitPrice(Money.of(unitPrice));
                }
            });
        }

        return skuUpdateMap;
    }

    /**
     * 构建SKU列表
     */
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
     * <p>两者仅作展示用冗余, 落库进 spu.expand JSON 列</p>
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
     * <p>skuCode = spuCode + "-" + 两位序号, 保证与所属 SPU 可视关联</p>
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
        spu.setMaxProfit(maxProfit);
    }

    /**
     * 构建SPU属性列表
     */
    private List<SpuAttributeDTO> buildSpuAttributeList(SpuDTO spuDTO, Long spuId) {
        List<SpuAttributeDTO> spuAttributeDTOList = new ArrayList<>();

        // 销售属性
        if (ObjectUtil.isNotEmpty(spuDTO.getSpuSaleAttributeList())) {
            List<SpuAttributeDTO> saleAttributeList = TransferUtils.transfers(
                    spuDTO.getSpuSaleAttributeList(), SpuAttributeDTO::new, (c, v) -> {
                        v.setId(SnowflakeGenerator.getSnowflakeId());
                        v.setSpuId(spuId);
                        v.setType(SpuEnum.SpuAttributeType.SALE);
                    });
            spuAttributeDTOList.addAll(saleAttributeList);
        }

        // 参数属性
        if (ObjectUtil.isNotEmpty(spuDTO.getSpuParamAttributeList())) {
            List<SpuAttributeDTO> paramAttributeList = TransferUtils.transfers(
                    spuDTO.getSpuParamAttributeList(), SpuAttributeDTO::new, (c, v) -> {
                        v.setId(SnowflakeGenerator.getSnowflakeId());
                        v.setSpuId(spuId);
                        v.setType(SpuEnum.SpuAttributeType.PARAM);
                    });
            spuAttributeDTOList.addAll(paramAttributeList);
        }

        return spuAttributeDTOList;
    }

    /**
     * 处理SPU属性变更
     */
    private void handleSpuAttributeChange(SpuDTO spuDTO, SpuUpdateRes spuUpdateRes) {
        if (ObjectUtil.isEmpty(spuDTO.getSpuSaleAttributeList())) {
            return;
        }

        SpuAttributeQuery spuAttributeQuery = new SpuAttributeQuery();
        spuAttributeQuery.setSpuId(spuDTO.getId());
        spuAttributeQuery.setType(SpuEnum.SpuAttributeType.SALE);

        List<SpuAttributeVO> oldSpuSaleAttributeList = spuRepository.querySpuAttributeList(spuAttributeQuery);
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
            if (sku.getId() != null && sku.getId() != 0) {
                throw new PlatformException(BaseErrorCode.PARAM, "覆盖更新sku不能携带ID");
            }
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
     * 更新参数属性
     */
    private void updateAttributes(SpuDTO spuDTO) {
        if (ObjectUtil.isEmpty(spuDTO.getSpuParamAttributeList())
                && ObjectUtil.isEmpty(spuDTO.getSpuSaleAttributeList())) {
            return;
        }
        SpuAttributeQuery spuAttributeQuery = new SpuAttributeQuery();
        spuAttributeQuery.setSpuId(spuDTO.getId());
        // 删除旧的参数属性
        spuRepository.attributeDeleteByQuery(spuAttributeQuery);

        // 插入新的参数属性
        List<SpuAttributeDTO> updateAttributeList = TransferUtils.transfers(
                spuDTO.getSpuParamAttributeList(), SpuAttributeDTO::new, (c, v) -> {
                    v.setType(SpuEnum.SpuAttributeType.PARAM);
                    v.setSpuId(spuDTO.getId());
                    v.setId(SnowflakeGenerator.getSnowflakeId());
                });

        // 插入新的销售属性
        updateAttributeList.addAll(TransferUtils.transfers(
                spuDTO.getSpuSaleAttributeList(), SpuAttributeDTO::new, (c, v) -> {
                    v.setType(SpuEnum.SpuAttributeType.SALE);
                    v.setSpuId(spuDTO.getId());
                    v.setId(SnowflakeGenerator.getSnowflakeId());
                }));
        spuRepository.spuAttributeListSave(updateAttributeList);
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
        if (count > 0) {
            throw new PlatformException(BaseErrorCode.EXIST_DATA);
        }

        if (categoryReq.getId() == null) {
            if (categoryReq.getAccountId() == null) {
                SpuCategoryQuery countQuery = new SpuCategoryQuery();
                countQuery.setAccountId(categoryReq.getAccountId());
                countQuery.setPid(categoryReq.getPid());
                countQuery.resetQueryList();
                List<Long> alreadyIdByPid = spuCategoryRepository.categoryPage(countQuery).getRecords()
                        .stream().map(SpuCategoryVO::getId).collect(Collectors.toList());
                if (alreadyIdByPid.size() > SysProperties.sameCategoryCount) {
                    throw new PlatformException(BaseErrorCode.PARAM, StrUtil.format("同级分类数量不能超过{},请删除一些", SysProperties.sameCategoryCount));
                }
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
        if (childCount > 0) {
            throw new PlatformException(BaseErrorCode.PARAM, "存在子分类，请先删除子分类");
        }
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

    /**
     * 同步 SPU 短视频绑定
     *
     * <p>{@code videoIds} 为 null 表示本次不改动, 空列表表示清空; 素材归属、来源与
     * 一视频一 SPU 规则由内容域裁决, 本方法只做跨域调用</p>
     *
     * @param spuDTO SPU 操作对象
     * @param spuId  SPU 主键
     */
    private void syncVideos(SpuDTO spuDTO, Long spuId) {
        if (spuDTO.getVideoIds() == null || spuId == null) {
            return;
        }
        // 登录态优先, 防前端伪造 accountId; 无登录态的系统调用才退化用入参
        Long loginAccountId = SecurityUtils.getAccountId();
        Long accountId = loginAccountId != null ? loginAccountId : spuDTO.getAccountId();
        materialVideoApi.syncSpuVideos(accountId, spuId, spuDTO.getVideoIds());
    }

}
