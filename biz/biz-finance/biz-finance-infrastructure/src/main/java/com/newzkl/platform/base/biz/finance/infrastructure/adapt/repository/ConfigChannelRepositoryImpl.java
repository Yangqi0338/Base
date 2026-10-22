package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.ConfigChannelDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.ConfigChannelDO;
import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.req.ConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2024/1/22 15:17
 */
@RequiredArgsConstructor
@Repository
public class ConfigChannelRepositoryImpl extends RepositorySupport implements ConfigChannelRepository {

    private final ConfigChannelDAO configChannelDAO;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveChannelConfig(ConfigChannelVO channelConfig) {
        ConfigChannelDO configChannel = new ConfigChannelDO();
        configChannel.setChannelId(channelConfig.getChannelId());
        configChannel.setPlatformConfig(channelConfig.getPlatformConfig());
        configChannel.setOperatorConfig(channelConfig.getOperatorConfig());
        configChannel.setPlatformNowValue(channelConfig.getPlatformNowValue());
        configChannel.setOperatorNowValue(channelConfig.getOperatorNowValue());

        ConfigChannelQuery query = new ConfigChannelQuery();
        query.setChannelId(channelConfig.getChannelId());
        LambdaQueryWrapper<ConfigChannelDO> queryWrapper = configChannelDAO.getLw(query);
        if (configChannelDAO.exists(queryWrapper)) {
            configChannelDAO.update(configChannel, queryWrapper);
        } else {
            configChannelDAO.insert(configChannel);
        }
    }

    @Override
    public ConfigChannelVO queryChannelConfig(Long channelId) {
        ConfigChannelQuery query = new ConfigChannelQuery();
        query.setChannelId(channelId);
        LambdaQueryWrapper<ConfigChannelDO> queryWrapper = configChannelDAO.getLw(query);
        ConfigChannelDO configChannel = configChannelDAO.selectOne(queryWrapper);
        return TransferUtils.transfer(configChannel, ConfigChannelVO.class);
    }

    @Override
    public List<ConfigChannelVO> queryChannelConfigs(List<Long> channelIds) {
        ConfigChannelQuery query = new ConfigChannelQuery();
        query.setChannelIdList(channelIds);
        List<ConfigChannelDO> configChannels = configChannelDAO.selectList(configChannelDAO.getLw(query));
        return TransferUtils.transfers(configChannels, ConfigChannelVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void alterChannelConfigNowValue(ConfigChannelVO channelConfig) {
        ConfigChannelQuery query = new ConfigChannelQuery();
        query.setChannelId(channelConfig.getChannelId());
        configChannelDAO.update(null, configChannelDAO.getLw(query)
                .toUpdate()
                .set(ConfigChannelDO::getPlatformNowValue, channelConfig.getPlatformNowValue())
                .set(ConfigChannelDO::getOperatorNowValue, channelConfig.getOperatorNowValue())
                .set(ConfigChannelDO::getCreateTime, LocalDateTime.now()));
    }

    @Override
    public List<BatchQueryConfigChannelRes> batchQueryChannelConfig(BatchQueryConfigChannelQuery req) {
        return configChannelDAO.batchQueryChannelConfig(req.getAccountId());
    }
}
