package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.DefaultStoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreChannelRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreStyleCodeRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreTotalSellNumRpcReq;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 门店 Facade
 * @date 2024/4/810:40
 */
public interface StoreFacade {

    boolean openStore(StoreRegisterReq req);

    /**
     * 批量查询门店基础信息
     *
     * <p>供跨域富化门店名称/LOGO。</p>
     *
     * @param query 门店ID列表
     * @return 门店基础信息列表
     */
    List<StoreInfoRpcVO> batchQueryStoreInfo(StoreBatchRpcQuery query);

    /**
     * 按渠道商查门店
     *
     * <p>供跨域判断渠道商是否已开店并取门店基础信息</p>
     *
     * @param query 渠道商ID
     * @return 门店基础信息, 无门店返回 null
     */
    StoreInfoRpcVO storeByChannelId(StoreChannelRpcQuery query);

    /**
     * 按门店ID查询基础信息
     *
     * @param query 门店ID
     * @return 门店基础信息, 无门店返回 null
     */
    StoreInfoRpcVO storeById(StoreRpcQuery query);

    /**
     * 获取账号的默认门店ID
     *
     * @param query 账号ID
     * @return 默认门店ID
     */
    Long defaultStoreId(DefaultStoreRpcQuery query);

    /**
     * 更新门店已发布样式编码
     *
     * @param req 门店ID与样式编码
     */
    void updateStyleCode(StoreStyleCodeRpcReq req);

    /**
     * 单调回写门店累计总销量
     *
     * <p>写入语义为只升不降, 并发回写时旧的小值不会覆盖新值。</p>
     *
     * @param req 门店ID与汇总总销量
     */
    void updateTotalSellNum(StoreTotalSellNumRpcReq req);

}
