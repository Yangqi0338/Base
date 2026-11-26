package com.newzkl.platform.base.biz.market.domain.cci.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityGoodsRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityRepository;
import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAwardDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityGoodsDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciGoodsSnapshot;
import com.newzkl.platform.base.biz.market.model.query.cci.CciActivityQuery;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivitySaveReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.CciAwardLevelVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CCI 分销活动领域服务实现
 *
 * <p>缓存口径: 聚合 JSON 存 {@link RedisEnum.Key#ACTIVITY_CCI_DETAIL}, 读 miss 回填 TTL 1800s,
 * 任何写动作 (保存/状态流转/选品变更) 后写后删; 活动不可用不缓存空值, 防误伤重建后的活动</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciActivityDomainImpl implements CciActivityDomain {
    /**
     * 活动详情缓存 TTL (秒)
     */
    private static final long DETAIL_CACHE_TTL_SECONDS = 1800L;

    private final CciActivityRepository cciActivityRepository;
    private final CciActivityGoodsRepository cciActivityGoodsRepository;
    private final GoodsApi goodsApi;
    private final DictApi dictApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CciActivitySaveReq req) {
        validateAwardGenerations(req.getAwards());
        CciActivityDTO activity = buildActivity(req);
        activity.setState(CciActivityEnum.State.NOT_START);
        Long activityId = cciActivityRepository.create(activity);

        saveGoods(activityId, req.getGoods());
        // 新活动无缓存, 统一写后删无害
        evictCache(activityId);
        return activityId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CciActivitySaveReq req) {
        ThrowsException.isTrue(req.getId() == null, BaseErrorCode.PARAM, "编辑CCI分销活动缺少活动ID");
        validateAwardGenerations(req.getAwards());
        CciActivityDTO exist = cciActivityRepository.detail(req.getId());
        ThrowsException.isTrue(exist == null, BaseErrorCode.CUSTOM, "CCI分销活动不存在");
        ThrowsException.isTrue(!editableState(exist.getState()), BaseErrorCode.CUSTOM, "当前活动状态不可编辑");

        CciActivityDTO activity = buildActivity(req);
        activity.setId(req.getId());
        cciActivityRepository.update(activity);
        cciActivityGoodsRepository.deleteByActivityId(req.getId());
        saveGoods(req.getId(), req.getGoods());
        evictCache(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pause(Long id) {
        CciActivityDTO exist = requireActivity(id);
        ThrowsException.isTrue(exist.getState() != CciActivityEnum.State.NOT_START
                        && exist.getState() != CciActivityEnum.State.RUNNING,
                BaseErrorCode.CUSTOM, "仅未开始或进行中的活动可暂停");
        cciActivityRepository.updateState(id, CciActivityEnum.State.PAUSED);
        evictCache(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resume(Long id) {
        CciActivityDTO exist = requireActivity(id);
        ThrowsException.isTrue(exist.getState() != CciActivityEnum.State.PAUSED,
                BaseErrorCode.CUSTOM, "仅已暂停的活动可恢复");
        cciActivityRepository.updateState(id, inferStateByTime(exist, LocalDateTime.now()));
        evictCache(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalid(Long id) {
        CciActivityDTO exist = requireActivity(id);
        ThrowsException.isTrue(exist.getState() == CciActivityEnum.State.ENDED
                        || exist.getState() == CciActivityEnum.State.INVALID,
                BaseErrorCode.CUSTOM, "已结束或已作废的活动不可再作废");
        cciActivityRepository.updateState(id, CciActivityEnum.State.INVALID);
        evictCache(id);
    }

    @Override
    public Page<CciActivityDTO> page(CciActivityQuery query) {
        return cciActivityRepository.page(query);
    }

    @Override
    public CciActivityAggregateDTO detailAggregate(Long id) {
        String cacheKey = RedisEnum.Key.ACTIVITY_CCI_DETAIL.getCode(String.valueOf(id));
        String cached = RedisUtil.get(cacheKey);
        if (cached != null) {
            return normalizeAwardUnits(JSONUtil.toBean(cached, CciActivityAggregateDTO.class));
        }
        CciActivityAggregateDTO aggregate = loadAggregate(id);
        if (aggregate == null) {
            return null;
        }
        RedisUtil.set(cacheKey, JSONUtil.toJsonStr(aggregate), DETAIL_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        return aggregate;
    }

    @Override
    public CciActivityAggregateDTO detailAggregateByNo(String activityNo) {
        CciActivityDTO activity = cciActivityRepository.detailByNo(activityNo);
        if (activity == null) {
            return null;
        }
        return detailAggregate(activity.getId());
    }

    @Override
    public boolean checkActivityUsable(Long activityId) {
        return usableAt(detailAggregate(activityId), LocalDateTime.now());
    }

    @Override
    public boolean usableAt(CciActivityAggregateDTO aggregate, LocalDateTime now) {
        if (aggregate == null || aggregate.getActivity() == null) {
            return false;
        }
        CciActivityDTO activity = aggregate.getActivity();
        LocalDateTime startTime = activity.getStartTime();
        LocalDateTime endTime = activity.getEndTime();
        // 未开始状态必须确有开始时间且已到达, 开始时间缺失无法确认已开始, 不判可用
        if (activity.getState() == CciActivityEnum.State.NOT_START) {
            if (startTime == null || now.isBefore(startTime)) {
                return false;
            }
        } else if (activity.getState() != CciActivityEnum.State.RUNNING) {
            return false;
        }
        if (startTime != null && now.isBefore(startTime)) {
            return false;
        }
        return endTime == null || !now.isAfter(endTime);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addGoods(Long activityId, List<CciActivitySaveReq.GoodsItem> goods) {
        requireActivity(activityId);
        int rows = saveGoods(activityId, goods);
        evictCache(activityId);
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeGoods(Long activityId, List<Long> goodsRowIds) {
        ThrowsException.isTrue(activityId == null, BaseErrorCode.PARAM, "移除活动商品缺少活动ID");
        ThrowsException.isTrue(goodsRowIds == null || goodsRowIds.isEmpty(), BaseErrorCode.PARAM, "移除活动商品缺少行ID");
        cciActivityGoodsRepository.updateState(goodsRowIds, CommonEnum.YesOrNo.NO);
        evictCache(activityId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncGoodsValidFlag(List<Long> spuIds, SpuEnum.State newState) {
        if (spuIds == null || spuIds.isEmpty() || newState == null) {
            return;
        }
        // 在售恢复正常, 其余状态 (平台下架/供应商下架/仓库中等) 置失效
        CciActivityEnum.GoodsFlag flag = newState == SpuEnum.State.SALE
                ? CciActivityEnum.GoodsFlag.NORMAL : CciActivityEnum.GoodsFlag.INVALID;
        List<Long> activityIds = cciActivityGoodsRepository.listActivityIdsBySpuIds(spuIds);
        int rows = cciActivityGoodsRepository.updateValidFlagBySpuIds(spuIds, flag);
        log.info("[market][cci] 商品销售状态联动活动商品失效标记, spuIdCount={}, newState={}, flag={}, activityCount={}, rows={}",
                spuIds.size(), newState, flag, activityIds.size(), rows);
        activityIds.forEach(this::evictCache);
    }

    @Override
    public List<Long> validSpuIds(Long activityId) {
        if (activityId == null) {
            return List.of();
        }
        return cciActivityGoodsRepository.listValidByActivityId(activityId).stream()
                .map(CciActivityGoodsDTO::getSpuId)
                .distinct()
                .toList();
    }

    @Override
    public List<CciActivityGoodsDTO> listGoods(Long activityId) {
        if (activityId == null) {
            return List.of();
        }
        return cciActivityGoodsRepository.listValidByActivityId(activityId);
    }

    @Override
    public List<CciActivityGoodsDTO> listGoodsByIds(List<Long> goodsIds) {
        if (goodsIds == null || goodsIds.isEmpty()) {
            return List.of();
        }
        return cciActivityGoodsRepository.listValidByIds(goodsIds);
    }

    @Override
    public long goodsCount(Long activityId) {
        if (activityId == null) {
            return 0;
        }
        return cciActivityGoodsRepository.countValidByActivityId(activityId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int advanceStateByTime(LocalDateTime now) {
        int ended = cciActivityRepository.endExpiredActivities(now);
        int started = cciActivityRepository.startDueActivities(now);
        return ended + started;
    }

    /**
     * 校验奖励配置代际完整且不重复
     *
     * @param awards 奖励配置项
     */
    private void validateAwardGenerations(List<CciActivitySaveReq.AwardItem> awards) {
        List<Integer> generations = awards.stream()
                .map(CciActivitySaveReq.AwardItem::getGeneration)
                .toList();
        boolean valid = generations.stream().allMatch(g -> g != null && g >= 0 && g <= 4)
                && generations.stream().distinct().count() == generations.size();
        ThrowsException.isTrue(!valid, BaseErrorCode.PARAM, "奖励配置代际必须为 0-4 且不重复");
    }

    /**
     * 入参转活动领域对象
     *
     * @param req 保存入参
     * @return 活动领域对象 (未带 id)
     */
    private CciActivityDTO buildActivity(CciActivitySaveReq req) {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setName(req.getName());
        activity.setIntro(req.getIntro());
        activity.setStartTime(req.getStartTime());
        activity.setEndTime(req.getEndTime());
        activity.setSettleNode(req.getSettleNode());
        activity.setRefundFlags(req.getRefundFlags());
        List<CciAwardLevelVO.LevelItem> levels = loadAwardLevels();
        activity.setLevelNames(levels.stream().map(CciAwardLevelVO.LevelItem::getRoleName).collect(Collectors.toList()));
        activity.setAwardNames(levels.stream().map(CciAwardLevelVO.LevelItem::getAwardName).collect(Collectors.toList()));
        activity.setAwards(buildAwards(req.getAwards(), levels));
        return activity;
    }

    /**
     * 入参奖励项转持久化列表
     *
     * <p>等级名称/奖项名称按代际取字典固化值, 不读入参 (入参已不含名称字段)</p>
     *
     * @param awards 奖励配置项
     * @param levels 字典等级配置 (代际→名称映射来源)
     * @return 奖励配置列表, 随活动主档 JSON 列整体落库
     */
    private List<CciActivityAwardDTO> buildAwards(List<CciActivitySaveReq.AwardItem> awards,
                                                  List<CciAwardLevelVO.LevelItem> levels) {
        Map<Integer, CciAwardLevelVO.LevelItem> levelMap = levels.stream()
                .collect(Collectors.toMap(CciAwardLevelVO.LevelItem::getGeneration, Function.identity()));
        List<CciActivityAwardDTO> awardList = new ArrayList<>();
        for (CciActivitySaveReq.AwardItem item : awards) {
            CciAwardLevelVO.LevelItem level = levelMap.get(item.getGeneration());
            CciActivityAwardDTO award = new CciActivityAwardDTO();
            award.setGeneration(item.getGeneration());
            award.setRoleName(level == null ? null : level.getRoleName());
            award.setAwardName(level == null ? null : level.getAwardName());
            award.setCommissionRate(item.getCommissionRate());
            award.setCommissionUnit(item.getCommissionUnit() == null
                    ? CciActivityEnum.AwardUnit.PERCENT : item.getCommissionUnit());
            award.setCciAmount(item.getCciAmount());
            award.setCciRate(item.getCciRate());
            award.setCciUnit(item.getCciUnit() == null
                    ? CciActivityEnum.AwardUnit.FIXED : item.getCciUnit());
            awardList.add(award);
        }
        return awardList;
    }

    /**
     * 读字典 CCI 分销奖项等级配置
     *
     * <p>字典码 {@link DictEnum.Key#CCI_AWARD_LEVEL} (1015); 字典未配置/解析失败时代际 0-4
     * 走内置默认值 (与 dict 预置 SQL 口径一致), 保证活动保存不因字典缺失失败</p>
     *
     * @return 5 项等级配置 (代际 0-4)
     */
    private List<CciAwardLevelVO.LevelItem> loadAwardLevels() {
        List<CciAwardLevelVO.LevelItem> levels = null;
        try {
            String value = dictApi.get(DictEnum.Key.CCI_AWARD_LEVEL.getCode());
            if (value != null && !value.isEmpty()) {
                levels = JSONUtil.toBean(value, CciAwardLevelVO.class).getLevels();
            }
        } catch (Exception e) {
            log.warn("[market][cci] 字典 CCI 分销奖项等级配置解析失败, 使用内置默认值", e);
        }
        if (levels == null || levels.isEmpty()) {
            return defaultAwardLevels();
        }
        return levels;
    }

    /**
     * 内置默认奖项等级配置 (代际 0-4)
     *
     * @return 与 dict 预置 SQL 一致的 5 项默认值
     */
    private static List<CciAwardLevelVO.LevelItem> defaultAwardLevels() {
        String[][] defaults = {
                {"0", "报单者", "自返奖励"},
                {"1", "一代", "直推奖"},
                {"2", "二代", "团队奖"},
                {"3", "三代", "团队奖"},
                {"4", "四代", "团队奖"},
        };
        List<CciAwardLevelVO.LevelItem> items = new ArrayList<>();
        for (String[] d : defaults) {
            CciAwardLevelVO.LevelItem item = new CciAwardLevelVO.LevelItem();
            item.setGeneration(Integer.valueOf(d[0]));
            item.setRoleName(d[1]);
            item.setAwardName(d[2]);
            items.add(item);
        }
        return items;
    }

    /**
     * 落选品商品行, 快照按当刻商品信息固化
     *
     * @param activityId 活动ID
     * @param goods 选品商品项
     * @return 插入行数
     */
    private int saveGoods(Long activityId, List<CciActivitySaveReq.GoodsItem> goods) {
        if (goods == null || goods.isEmpty()) {
            return 0;
        }
        // 批量取 SPU 当刻信息固化快照, 查不到的商品拒绝入活动 (脏引用)
        List<Long> spuIds = goods.stream().map(CciActivitySaveReq.GoodsItem::getSpuId).distinct().toList();
        Map<Long, ApiSpuVO> spuMap = goodsApi.spuListByIds(spuIds).stream()
                .collect(Collectors.toMap(ApiSpuVO::getId, Function.identity()));
        List<CciActivityGoodsDTO> goodsList = new ArrayList<>();
        for (CciActivitySaveReq.GoodsItem item : goods) {
            ApiSpuVO spu = spuMap.get(item.getSpuId());
            ThrowsException.isTrue(spu == null, BaseErrorCode.CUSTOM, "商品不存在或已下架, spuId=" + item.getSpuId());
            CciActivityGoodsDTO goodsDTO = new CciActivityGoodsDTO();
            goodsDTO.setActivityId(activityId);
            goodsDTO.setChannelId(item.getChannelId());
            goodsDTO.setSpuId(item.getSpuId());
            goodsDTO.setSkuId(item.getSkuId());
            CciGoodsSnapshot snapshot = new CciGoodsSnapshot();
            snapshot.setGoodsName(spu.getName());
            snapshot.setMainImg(spu.getImg());
            snapshot.setSalePrice(spu.getUnitPrice());
            goodsDTO.setGoodsSnapshot(snapshot);
            goodsDTO.setCommissionCci(item.getCommissionCci());
            goodsDTO.setCommissionUnit(item.getCommissionUnit() == null
                    ? CciActivityEnum.AwardUnit.FIXED : item.getCommissionUnit());
            goodsDTO.setState(CommonEnum.YesOrNo.YES);
            goodsDTO.setValidFlag(CciActivityEnum.GoodsFlag.NORMAL);
            goodsList.add(goodsDTO);
        }
        return cciActivityGoodsRepository.batchCreate(goodsList);
    }

    /**
     * 查活动或抛业务异常
     *
     * @param id 活动ID
     * @return 活动领域对象
     */
    private CciActivityDTO requireActivity(Long id) {
        CciActivityDTO exist = cciActivityRepository.detail(id);
        ThrowsException.isTrue(exist == null, BaseErrorCode.CUSTOM, "CCI分销活动不存在");
        return exist;
    }

    /**
     * 状态可编辑判断
     *
     * @param state 活动状态
     * @return 未开始/进行中/已暂停返回 true
     */
    private boolean editableState(CciActivityEnum.State state) {
        return state == CciActivityEnum.State.NOT_START
                || state == CciActivityEnum.State.RUNNING
                || state == CciActivityEnum.State.PAUSED;
    }

    /**
     * 按当前时间推算恢复后的活动状态
     *
     * @param activity 活动领域对象
     * @param now 判定时点
     * @return 推算状态
     */
    private CciActivityEnum.State inferStateByTime(CciActivityDTO activity, LocalDateTime now) {
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
            return CciActivityEnum.State.ENDED;
        }
        if (activity.getStartTime() != null && !now.isBefore(activity.getStartTime())) {
            return CciActivityEnum.State.RUNNING;
        }
        return CciActivityEnum.State.NOT_START;
    }

    /**
     * 查库组装活动聚合 (缓存 miss 路径)
     *
     * @param id 活动ID
     * @return 活动聚合, 活动不存在返回 null
     */
    private CciActivityAggregateDTO loadAggregate(Long id) {
        CciActivityDTO activity = cciActivityRepository.detail(id);
        if (activity == null) {
            return null;
        }
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        aggregate.setAwards(activity.getAwards() == null ? List.of() : activity.getAwards());
        return normalizeAwardUnits(aggregate);
    }

    /**
     * 归一奖励配置单位 (存量数据缺省兜底)
     *
     * <p>存量 awards JSON 无单位字段, 反序列化后为 null; 缺省口径与历史计算语义一致:
     * 佣金 PERCENT / CCI FIXED, 保证老活动计算结果不变</p>
     *
     * @param aggregate 活动聚合
     * @return 同一聚合对象 (奖励单位已归一)
     */
    private CciActivityAggregateDTO normalizeAwardUnits(CciActivityAggregateDTO aggregate) {
        if (aggregate != null && aggregate.getAwards() != null) {
            aggregate.getAwards().forEach(award -> {
                award.setCommissionUnit(award.getCommissionUnit() == null
                        ? CciActivityEnum.AwardUnit.PERCENT : award.getCommissionUnit());
                award.setCciUnit(award.getCciUnit() == null
                        ? CciActivityEnum.AwardUnit.FIXED : award.getCciUnit());
            });
        }
        return aggregate;
    }

    /**
     * 写后删活动相关缓存
     *
     * @param activityId 活动ID
     */
    private void evictCache(Long activityId) {
        RedisUtil.del(RedisEnum.Key.ACTIVITY_CCI_DETAIL.getCode(String.valueOf(activityId)),
                RedisEnum.Key.ACTIVITY_CCI_GOODS.getCode(String.valueOf(activityId)));
    }
}
