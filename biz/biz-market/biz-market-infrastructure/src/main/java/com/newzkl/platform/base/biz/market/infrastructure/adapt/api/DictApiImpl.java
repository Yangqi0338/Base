package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code DictApi} 的跨域实现
 *
 * <p>经 {@link IDictFacade} 调 biz-sys 字典能力。</p>
 *
 * @author KC
 */
@Slf4j
@Component("marketDictApi")
public class DictApiImpl implements DictApi {

    @RpcReference
    private IDictFacade dictFacade;

    @Override
    public String get(Long code) {
        String value = dictFacade.get(DictRpcQuery.of(code));
        if (value == null || value.isBlank()) {
            log.warn("[market][dict] 字典项为空 code={}", code);
        }
        return value;
    }
}
