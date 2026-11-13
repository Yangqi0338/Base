package com.newzkl.platform.base.biz.market.action.controller;

import com.newzkl.platform.base.biz.market.application.service.MarketGoodsTagService;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.MarketGoodsService;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 市场商品服务控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("/marketGoods")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("市场商品")
public class MarketGoodsController {

    private final GoodsRelationDomain goodsRelationDomain;

    private final MarketGoodsService marketGoodsService;
    private final MarketGoodsTagService tagService;

    /**
     * 市场添加商品
     *
     * @param req 保存商品关系请求
     * @return 操作结果
     */
    @PostMapping("/saveMarketGoodsRelation")
    @FuncPermission("市场添加商品")
    public PlatformResult<Object> saveMarketGoodsRelation(@RequestBody SaveGoodsRelationReq req) {
        marketGoodsService.saveMarketGoodsRelation(req);
        return PlatformResult.success();
    }

    /**
     * 平台查询市场商品
     *
     * @param req 查询条件
     * @return 市场商品列表
     */
    @PostMapping("/platformQueryMarketGoodsList")
    public PlatformResult<Page<GoodsRelationListVO>> platformQueryMarketGoodsList(@RequestBody GoodsListQuery req) {
        return PlatformResult.success(tagService.fill(goodsRelationDomain.platformQueryMarketGoodsList(req)));
    }

    /**
     * 渠道商查询选品列表
     *
     * @param req 查询条件
     * @return 选品列表
     */
    @ChainEvidenceView
    @PostMapping("/channelQuerySelectGoodsList")
    public PlatformResult<Page<GoodsRelationListVO>> channelQuerySelectGoodsList(@RequestBody MarketGoodsQuery req) {
        return PlatformResult.success(tagService.fill(goodsRelationDomain.channelQuerySelectGoodsList(req)));
    }

    /**
     * 渠道商取消选品
     *
     * @param id 铺货记录ID
     * @return 操作结果
     */
    @PostMapping("/channelCancelSelected/{id}")
    @FuncPermission("渠道商取消选品")
    @ApiPending
    public PlatformResult<Object> channelCancelSelected(@PathVariable Long id) {
        goodsRelationDomain.channelCancelSelected(id);
        return PlatformResult.success();
    }
}
