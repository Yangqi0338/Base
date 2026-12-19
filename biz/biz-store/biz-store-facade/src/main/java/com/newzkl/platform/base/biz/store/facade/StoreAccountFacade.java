package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.StoreAccountBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountPaySaveReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountRelationRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountSaveReq;

import java.util.List;

/**
 * 门店用户关系facade
 */
public interface StoreAccountFacade {

    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    void createStoreAccount(StoreAccountSaveReq req);

    /**
     * 注册时绑定来源门店，门店不存在或写入失败时抛出异常，供注册事务回滚。
     *
     * @param req 会员账号与来源门店
     */
    void bindOnRegistration(StoreAccountSaveReq req);

    /**
     * 门店客户支付事件
     *
     * <p>会员首次支付成功建立门店绑定, 已有绑定只刷新最后支付信息, 不重复新增</p>
     *
     * @param req 支付事件入参
     */
    void storeAccountPayEvent(StoreAccountPaySaveReq req);

    /**
     * 按会员账号批量查询默认关联门店
     *
     * @param query 会员账号ID列表
     * @return 会员账号与默认门店关联列表, 无关联返回空列表
     */
    List<StoreAccountRelationRpcVO> batchQueryByAccountIds(StoreAccountBatchRpcQuery query);
}
