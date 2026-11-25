package com.newzkl.platform.base.biz.market.domain.cci.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityAwardRepository;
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
    private final CciActivityAwardRepository cciActivityAwardRepository;
    private final CciActivityGoodsRepository cciActivityGoodsRepository;
    private final GoodsApi goodsApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CciActivitySaveReq req) {
        validateAwardGenerations(req.getAwards());
        CciActivityDTO activity = buildActivity(req);
        activity.setState(CciActivityEnum.State.NOT_START);
        Long activityId = cciActivityRepository.create(activity);

        saveAwards(activityId, req.getAwards());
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
        cciActivityAwardRepository.deleteByActivityId(req.getId());
        saveAwards(req.getId(), req.getAwards());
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
            return JSONUtil.toBean(cached, CciActivityAggregateDTO.class);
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
                .collect(Collectors.toList());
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
        activity.setLevelNames(req.getLevelNames());
        activity.setAwardNames(req.getAwardNames());
        return activity;
    }

    /**
     * 落奖励配置行
     *
     * @param activityId 活动ID
     * @param awards 奖励配置项
     */
    private void saveAwards(Long activityId, List<CciActivitySaveReq.AwardItem> awards) {
        List<CciActivityAwardDTO> awardList = new ArrayList<>();
        for (CciActivitySaveReq.AwardItem item : awards) {
            CciActivityAwardDTO award = new CciActivityAwardDTO();
            award.setActivityId(activityId);
            award.setGeneration(item.getGeneration());
            award.setRoleName(item.getRoleName());
            award.setAwardName(item.getAwardName());
            award.setCommissionRate(item.getCommissionRate());
            award.setCciAmount(item.getCciAmount());
            awardList.add(award);
        }
        cciActivityAwardRepository.batchCreate(awardList);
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
        aggregate.setAwards(cciActivityAwardRepository.listByActivityId(id));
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
