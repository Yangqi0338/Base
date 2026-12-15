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
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired(required = false)
    private TenantChannelPolicy tenantChannelPolicy = channelId -> false;
    
    /**
     * 保存渠道商配置(存在则整行覆盖, 不存在则新增)
     *
     * <p>{@code palletScope} 为 null 时不写该列: MyBatis-Plus 默认空值不参与 {@code SET},
     * 更新路径保留库内已有选品范围; 新增路径落库表默认值 {@code ALL_PLATFORM}(1)。</p>
     *
     * @param channelConfig 渠道商配置(含选品范围)
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveChannelConfig(ConfigChannelVO channelConfig) {
        // 注册、服务费配置和 RPC 共用该写入入口，按目标账号检查选品范围。
        ChannelEnum.PalletScope scope = channelConfig.getPalletScope();
        if (scope != null) {
            ThrowsException.isTrue(scope.tenantOnly() != tenantChannelPolicy.isTenantChannel(channelConfig.getChannelId()),
                    BaseErrorCode.PARAM, "选品范围与渠道商身份不匹配");
        }
        ConfigChannelDO configChannel = new ConfigChannelDO();
        configChannel.setChannelId(channelConfig.getChannelId());
        configChannel.setPlatformConfig(channelConfig.getPlatformConfig());
        configChannel.setOperatorConfig(channelConfig.getOperatorConfig());
        configChannel.setPlatformNowValue(channelConfig.getPlatformNowValue());
        configChannel.setOperatorNowValue(channelConfig.getOperatorNowValue());
        configChannel.setPalletScope(channelConfig.getPalletScope());

        ConfigChannelQuery query = new ConfigChannelQuery();
        query.setChannelId(channelConfig.getChannelId());
        LambdaQueryWrapper<ConfigChannelDO> queryWrapper = configChannelDAO.getLw(query);
        if (configChannelDAO.exists(queryWrapper)) {
            configChannelDAO.update(configChannel, queryWrapper);
        } else {
            if (scope == null && tenantChannelPolicy.isTenantChannel(channelConfig.getChannelId())) {
                configChannel.setPalletScope(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
            }
            configChannelDAO.insert(configChannel);
        }
    }

    /**
     * 查询渠道商配置
     *
     * <p>回显选品范围真值: {@code pallet_scope} 列随 {@link ConfigChannelVO#getPalletScope()} 原样带出,
     * 列历史为空时由上层按 {@code ALL_PLATFORM} 兜底。</p>
     *
     * @param channelId 渠道商账号ID
     * @return 渠道商配置; 不存在返回 null
     */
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
