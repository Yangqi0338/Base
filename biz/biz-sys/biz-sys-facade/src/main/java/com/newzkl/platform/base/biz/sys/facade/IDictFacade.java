package com.newzkl.platform.base.biz.sys.facade;

import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;

/**
 * @author muc_fang
 * @Description: 字典
 * @date 2023/12/1411:51
 */
public interface IDictFacade {
    /**
     * 按业务键取字典值
     *
     * @param query 字典查询入参(业务键取 DictEnum.Key 写死码值)
     * @return 字典值, 不存在返回 null
     */
    String get(DictRpcQuery query);

    /**
     * 按业务键写入字典值
     *
     * @param req 字典写入入参(业务键 + 字典值)
     */
    void set(DictRpcReq req);
}
