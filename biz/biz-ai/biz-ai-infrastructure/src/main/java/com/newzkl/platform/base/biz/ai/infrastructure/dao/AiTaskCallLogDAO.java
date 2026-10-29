package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskCallLogDO;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 调用日志数据库访问接口
 */
@Mapper
public interface AiTaskCallLogDAO extends BaseMapper<AiTaskCallLogDO> {

    /**
     * 构建调用日志分页查询条件
     *
     * @param query 分页查询参数
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiTaskCallLogDO> getLw(AiTaskCallLogQuery query) {
        BaseLambdaQueryWrapper<AiTaskCallLogDO> wrapper = new BaseLambdaQueryWrapper<>(AiTaskCallLogDO.class);
        // Base 扩展方法必须写在继承方法之前: 链式经过 eq 后会退化为 LambdaQueryWrapper, 再调 notEmptyEq 会编译不过
        wrapper.notEmptyEq(AiTaskCallLogDO::getModel, query.getModel())
                .notEmptyEq(AiTaskCallLogDO::getScene, query.getScene())
                .eq(query.getBizType() != null, AiTaskCallLogDO::getBizType,
                        query.getBizType() != null ? query.getBizType().name() : null)
                .eq(query.getAccountId() != null, AiTaskCallLogDO::getAccountId, query.getAccountId())
                .eq(query.getStatus() != null, AiTaskCallLogDO::getStatus,
                        query.getStatus() != null ? query.getStatus().getCode() : null)
                .ge(query.getBeginTime() != null, AiTaskCallLogDO::getCreateTime, query.getBeginTime())
                .le(query.getEndTime() != null, AiTaskCallLogDO::getCreateTime, query.getEndTime())
                .orderByDesc(AiTaskCallLogDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
