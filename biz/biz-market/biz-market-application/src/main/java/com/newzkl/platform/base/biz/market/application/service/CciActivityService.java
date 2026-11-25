package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciChannelGoodsDTO;
import com.newzkl.platform.base.biz.market.model.query.cci.CciActivityQuery;
import com.newzkl.platform.base.biz.market.model.query.cci.CciChannelGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivityGoodsRemoveReq;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivityGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivitySaveReq;

/**
 * CCI 分销活动管理端服务 (编排层)
 *
 * <p>写动作直透 domain (事务落 domain service), 读动作编排聚合填充
 * (详情补商品集、列表补商品数、选品行补在活动标记)</p>
 *
 * @author noah
 */
public interface CciActivityService {

    /**
     * 活动分页 (含有效商品数)
     *
     * @param query 活动查询
     * @return 活动分页
     */
    Page<CciActivityDTO> page(CciActivityQuery query);

    /**
     * 活动详情 (活动 + 奖励配置 + 有效商品集)
     *
     * @param id 活动ID
     * @return 活动聚合, 不存在抛业务异常
     */
    CciActivityAggregateDTO detail(Long id);

    /**
     * 新建活动
     *
     * @param req 保存入参
     * @return 新活动ID
     */
    Long create(CciActivitySaveReq req);

    /**
     * 编辑活动
     *
     * @param req 保存入参 (id 必带)
     */
    void update(CciActivitySaveReq req);

    /**
     * 暂停活动
     *
     * @param id 活动ID
     */
    void pause(Long id);

    /**
     * 恢复活动
     *
     * @param id 活动ID
     */
    void resume(Long id);

    /**
     * 作废活动
     *
     * @param id 活动ID
     */
    void invalid(Long id);

    /**
     * 渠道商已选品分页 (选品弹窗, 回填是否已在活动标记)
     *
     * @param query 选品查询
     * @return 已选 SPU 分页
     */
    Page<CciChannelGoodsDTO> channelGoods(CciChannelGoodsQuery query);

    /**
     * 追加活动商品 (写快照, 写后删缓存)
     *
     * @param req 追加入参
     * @return 插入行数
     */
    int addGoods(CciActivityGoodsReq req);

    /**
     * 移除活动商品 (状态置无效, 写后删缓存)
     *
     * @param req 移除入参
     */
    void removeGoods(CciActivityGoodsRemoveReq req);
}
