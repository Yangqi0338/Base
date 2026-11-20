package com.newzkl.platform.base.biz.sys.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.sys.domain.adapt.repository.AppVersionRepository;
import com.newzkl.platform.base.biz.sys.domain.service.AppVersionDomain;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import com.newzkl.platform.base.biz.sys.model.appversion.vo.AppVersionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * app 版本领域服务实现
 *
 * @author fang
 */
@Service
@RequiredArgsConstructor
public class AppVersionDomainImpl implements AppVersionDomain {

    private final AppVersionRepository appVersionRepository;

    @Override
    public Page<AppVersionVO> queryAppVersionList(AppVersionQuery query) {
        // appCode 与 appName 都不传时查询会退化为全表扫描, 按约定直接返回空分页
        if (StrUtil.isAllBlank(query.getAppCode(), query.getAppName())) {
            return new Page<>(query.getPageNo(), query.getPageSize());
        }
        return appVersionRepository.queryAppVersionList(query);
    }

    @Override
    public void saveAppVersion(AppVersionVO appVersion) {
        appVersionRepository.saveAppVersion(appVersion);
    }

    @Override
    public AppVersionVO queryAppNewVersion(String appCode) {
        return appVersionRepository.queryAppNewVersion(appCode);
    }
}
