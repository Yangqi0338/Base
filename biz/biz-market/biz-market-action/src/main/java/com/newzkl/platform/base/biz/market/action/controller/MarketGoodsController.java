package com.newzkl.platform.base.biz.market.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.MarketGoodsService;
import com.newzkl.platform.base.biz.market.application.service.MarketGoodsTagService;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
     * 查询当前供应商绑定市场的商品
     *
     * @param query 商品筛选、排序与分页条件
     * @return 商品分页
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/supplierQueryMarketGoodsList")
    @ChainEvidenceView
    public PlatformResult<Page<SupplierMarketGoodsRes>> supplierQueryMarketGoodsList(
            @Valid @RequestBody SupplierMarketGoodsQuery query) {
        query.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(tagService.fill(marketGoodsService.supplierMarketGoods(query)));
    }

    /**
     * 查询当前供应商绑定市场的商品分类
     *
     * @return 去重后的商品分类
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/queryMarketGoodsCategories")
    public PlatformResult<List<MarketGoodsCategoryRes>> queryMarketGoodsCategories() {
        return PlatformResult.success(marketGoodsService.marketGoodsCategories(SecurityUtils.getAccountId()));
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
