package com.newzkl.platform.base.biz.market.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.RedemptionCodeDO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 兑换码券码表Mapper接口
 */
@Mapper
public interface RedemptionCodeDAO extends BaseMapper<RedemptionCodeDO> {

    /**
     * 构建券码查询条件
     *
     * @param req 查询入参
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<RedemptionCodeDO> getLw(RedemptionCodeQuery req) {
        BaseLambdaQueryWrapper<RedemptionCodeDO> wrapper = new BaseLambdaQueryWrapper<>(RedemptionCodeDO.class);
        wrapper.eq(req.getBatchId() != null, RedemptionCodeDO::getBatchId, req.getBatchId());
        wrapper.eq(StrUtil.isNotBlank(req.getCode()), RedemptionCodeDO::getCode, req.getCode());
        wrapper.eq(StrUtil.isNotBlank(req.getPhone()), RedemptionCodeDO::getUsedPhone, req.getPhone());
        wrapper.eq(req.getAccountId() != null, RedemptionCodeDO::getUsedAccountId, req.getAccountId());
        wrapper.eq(req.getState() != null, RedemptionCodeDO::getState, req.getState());
        wrapper.orderByDesc(RedemptionCodeDO::getId);
        wrapper.orderBy(req);
        return wrapper;
    }

    /**
     * 按券码查询
     *
     * @param code 券码
     * @return 券码行, 不存在返回 null
     */
    default RedemptionCodeDO selectByCode(String code) {
        LambdaQueryWrapper<RedemptionCodeDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RedemptionCodeDO::getCode, code);
        return selectOne(wrapper);
    }

    /**
     * 查询已存在的券码
     *
     * @param codes 券码集合
     * @return 已存在券码集合, 无数据返回空集合
     */
    default Set<String> selectExistingCodes(Collection<String> codes) {
        QueryWrapper<RedemptionCodeDO> wrapper = new QueryWrapper<>();
        wrapper.select("code").in("code", codes);
        return selectObjs(wrapper).stream().map(Object::toString).collect(Collectors.toSet());
    }

    /**
     * 统计批次下指定状态的券码数量
     *
     * @param batchId 批次ID
     * @param state   券码状态
     * @return 数量
     */
    default long countByBatchAndState(Long batchId, RedemptionCodeEnum.CodeState state) {
        LambdaQueryWrapper<RedemptionCodeDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RedemptionCodeDO::getBatchId, batchId)
                .eq(RedemptionCodeDO::getState, state);
        return selectCount(wrapper);
    }

    /**
     * 按批次批量统计指定状态的券码数量
     *
     * @param batchIds 批次ID集合
     * @param state    券码状态
     * @return 批次ID到数量的映射, 无数据返回空 Map
     */
    default Map<Long, Long> countByBatchIdsAndState(List<Long> batchIds, RedemptionCodeEnum.CodeState state) {
        QueryWrapper<RedemptionCodeDO> wrapper = new QueryWrapper<>();
        wrapper.select("batch_id", "COUNT(*) AS total")
                .in("batch_id", batchIds)
                .eq("state", state.getCode())
                .groupBy("batch_id");
        List<Map<String, Object>> rows = selectMaps(wrapper);
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object batchId = row.get("batch_id");
            Object total = row.get("total");
            if (batchId != null && total != null) {
                result.put(Long.valueOf(batchId.toString()), Long.valueOf(total.toString()));
            }
        }
        return result;
    }

    /**
     * 统计批次下指定账号已使用的券码数量
     *
     * @param batchId   批次ID
     * @param accountId 账号ID
     * @return 数量
     */
    default long countUsedByBatchAndAccount(Long batchId, Long accountId) {
        LambdaQueryWrapper<RedemptionCodeDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RedemptionCodeDO::getBatchId, batchId)
                .eq(RedemptionCodeDO::getUsedAccountId, accountId)
                .eq(RedemptionCodeDO::getState, RedemptionCodeEnum.CodeState.USED);
        return selectCount(wrapper);
    }

    /**
     * 把未使用券码置为已使用并写入核销信息
     *
     * @param id        券码行ID
     * @param accountId 使用账号ID
     * @param phone     使用手机号
     * @param usedTime  使用时间
     * @return 更新行数, 0 表示状态已被其他请求改变
     */
    default int use(Long id, Long accountId, String phone, LocalDateTime usedTime) {
        LambdaUpdateWrapper<RedemptionCodeDO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(RedemptionCodeDO::getId, id)
                .eq(RedemptionCodeDO::getState, RedemptionCodeEnum.CodeState.UNUSED)
                .set(RedemptionCodeDO::getState, RedemptionCodeEnum.CodeState.USED)
                .set(RedemptionCodeDO::getUsedAccountId, accountId)
                .set(RedemptionCodeDO::getUsedPhone, phone)
                .set(RedemptionCodeDO::getUsedTime, usedTime);
        return update(null, wrapper);
    }

    /**
     * 把批次下未使用券码批量置为目标状态
     *
     * @param batchId 批次ID
     * @param target  目标状态
     * @return 更新行数
     */
    default int updateStateByBatch(Long batchId, RedemptionCodeEnum.CodeState target) {
        LambdaUpdateWrapper<RedemptionCodeDO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(RedemptionCodeDO::getBatchId, batchId)
                .eq(RedemptionCodeDO::getState, RedemptionCodeEnum.CodeState.UNUSED)
                .set(RedemptionCodeDO::getState, target);
        return update(null, wrapper);
    }
}
