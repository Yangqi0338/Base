package com.newzkl.platform.base.biz.sys.infrastructure.gateway;


import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * @author muc_fang
 * @Description: 字典
 * @date 2023/12/1411:56
 */
@Component
@RequiredArgsConstructor
public class DictFacadeImpl implements IDictFacade {

    private final DictDomain dictDomain;

    @Override
    public String get(Long code) {
        DictRes dictRes = dictDomain.dictVOByCode(code);
        if(dictRes == null){
            return null;
        }
        return dictRes.getValue();
    }

    @Override
    public void set(Long code, String value) {
        DictReq dictReq = new DictReq();
        dictReq.setCode(code);
        dictReq.setValue(value);
        dictDomain.dictSave(dictReq);
    }
}
