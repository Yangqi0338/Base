package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.ConfigChannelDO;
import com.newzkl.platform.base.biz.finance.model.account.req.ConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ConfigChannelDAO继承基类
 */
@Mapper
public interface ConfigChannelDAO extends BaseMapper<ConfigChannelDO> {

    /**
     * 构建渠道商配置查询条件
     *
     * <p>合并原 {@code getLw(Long channelId)} 与 {@code getLwByChannelIds(List)}:
     * channelIdList 非 null 时按集合拼 {@code IN} (空集合仍拼 {@code IN ()}, 与旧实现一致);
     * 否则按 channelId 等值匹配 (channelId 为 null 时仍拼 {@code channel_id = null}, 与旧实现一致)。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<ConfigChannelDO> getLw(ConfigChannelQuery query) {
        BaseLambdaQueryWrapper<ConfigChannelDO> wrapper = new BaseLambdaQueryWrapper<>(ConfigChannelDO.class);
        if (query == null) {
            return wrapper;
        }
        if (query.getChannelIdList() != null) {
            wrapper.in(ConfigChannelDO::getChannelId, query.getChannelIdList());
        } else {
            wrapper.eq(ConfigChannelDO::getChannelId, query.getChannelId());
        }
        return wrapper;
    }

    /**
     * 批量查询渠道商配置
     *
     * @param channelIds
     * @return
     */
    List<BatchQueryConfigChannelRes> batchQueryChannelConfig(@Param("list") List<Long> channelIds);

}
