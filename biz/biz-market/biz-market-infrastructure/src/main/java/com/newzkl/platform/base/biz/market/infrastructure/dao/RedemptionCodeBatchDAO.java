package com.newzkl.platform.base.biz.market.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.RedemptionCodeBatchDO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * 兑换码批次表Mapper接口
 */
@Mapper
public interface RedemptionCodeBatchDAO extends BaseMapper<RedemptionCodeBatchDO> {

    /**
     * 构建兑换码批次查询条件
     *
     * <p>名称与关联词模糊匹配, 适用对象按逗号列表命中, 兑换时间按窗口是否有交集过滤</p>
     *
     * @param req 查询入参
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<RedemptionCodeBatchDO> getLw(RedemptionCodeBatchQuery req) {
        BaseLambdaQueryWrapper<RedemptionCodeBatchDO> wrapper = new BaseLambdaQueryWrapper<>(RedemptionCodeBatchDO.class);
        wrapper.like(StrUtil.isNotBlank(req.getActivityName()),
                RedemptionCodeBatchDO::getActivityName, req.getActivityName());
        wrapper.like(StrUtil.isNotBlank(req.getAssociationWord()),
                RedemptionCodeBatchDO::getAssociationWord, req.getAssociationWord());
        wrapper.eq(req.getRelationType() != null, RedemptionCodeBatchDO::getRelationType, req.getRelationType());
        if (req.getApplicableIdentity() != null) {
            wrapper.apply("FIND_IN_SET({0}, applicable_identities)", req.getApplicableIdentity().getCodeStr());
        }
        wrapper.eq(req.getState() != null, RedemptionCodeBatchDO::getState, req.getState());
        wrapper.ge(req.getRedeemStartTime() != null, RedemptionCodeBatchDO::getEndTime, req.getRedeemStartTime());
        wrapper.le(req.getRedeemEndTime() != null, RedemptionCodeBatchDO::getStartTime, req.getRedeemEndTime());
        wrapper.orderByDesc(RedemptionCodeBatchDO::getId);
        wrapper.orderBy(req);
        return wrapper;
    }

    /**
     * 按当前状态流转批次状态
     *
     * @param id   批次ID
     * @param from 当前状态
     * @param to   目标状态
     * @return 更新行数, 0 表示状态已被其他请求改变
     */
    default int updateState(Long id, RedemptionCodeEnum.BatchState from, RedemptionCodeEnum.BatchState to) {
        LambdaUpdateWrapper<RedemptionCodeBatchDO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(RedemptionCodeBatchDO::getId, id)
                .eq(RedemptionCodeBatchDO::getState, from)
                .set(RedemptionCodeBatchDO::getState, to);
        return update(null, wrapper);
    }
}
