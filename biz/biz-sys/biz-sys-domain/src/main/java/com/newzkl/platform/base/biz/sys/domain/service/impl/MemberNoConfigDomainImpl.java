package com.newzkl.platform.base.biz.sys.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.domain.service.MemberNoConfigDomain;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfigSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 后台和发号器共用同一份会员靓号字典。 */
@Service
@RequiredArgsConstructor
public class MemberNoConfigDomainImpl implements MemberNoConfigDomain, MemberNoConfigSource {
    private static final DictEnum.Key KEY = DictEnum.Key.MEMBER_NO_CONFIG;
    private final DictDomain dictDomain;

    @Override
    public MemberNoConfig get() {
        return load();
    }

    @Override
    public MemberNoConfig load() {
        DictRes row = dictDomain.dictVOByCode(KEY.getCode());
        if (row == null || StrUtil.isBlank(row.getValue())) {
            return new MemberNoConfig();
        }
        MemberNoConfig config = JSONUtil.toBean(row.getValue(), MemberNoConfig.class);
        config.validate();
        return config;
    }

    @Override
    public void save(MemberNoConfig config) {
        ThrowsException.isNull(config, BaseErrorCode.PARAM, "会员靓号配置不能为空");
        try {
            config.validate();
        } catch (IllegalArgumentException e) {
            throw new BusinessException(BaseErrorCode.PARAM, e.getMessage());
        }
        DictReq req = new DictReq();
        req.setCode(KEY.getCode());
        req.setDesc(KEY.getValue());
        req.setValue(JSONUtil.toJsonStr(config));
        dictDomain.dictSave(req);
    }
}
