package com.newzkl.platform.base.biz.market.action.controller;

import cn.hutool.core.lang.Opt;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.market.domain.distribution.StoreGoodsDomain;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.market.model.req.distribution.DistributionsBatchUpdateReq;
import com.newzkl.platform.base.biz.market.model.req.distribution.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionCategoryVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsListOPVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionRandomVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 铺货相关控制器
 *
 * <p>迁移自 {@code com.zkl.scm.market.interfaces.distribution.DistributionController},
 * 类级与方法级路径、HTTP verb 逐字沿用。</p>
 *
 * <p>端点迁移说明:</p>
 * <ul>
 *   <li>{@code GET /getDistributionGoodsDetail} 与 {@code GET /getDistributionGoodsDetailByStoreId}
 *       已迁: 经 market 域 {@code GoodsApi} 出站端口 (@RpcReference biz-goods {@code ISpuFacade})
 *       组装 spu/sku 详情; 前者门店 ID 取入参或当前账号, 后者强制取入参 (2026-09-15, planning 57)。</li>
 *   <li>{@code POST /recoverGoods/&#123;goodsId&#125;} 已迁。</li>
 * </ul>
 *
 * @author KC
 */
@RestController
@RequestMapping("/distribution")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("铺货管理")
public class StoreGoodsController {

    private final StoreGoodsDomain storeGoodsDomain;
    private final StoreGoodsService storeGoodsService;

    /**
     * 查询铺货列表-渠道商
     *
     * @param req 查询条件
     * @return 铺货列表
     */
    @PostMapping("/queryDistributions")
    public PlatformResult<Page<DistributionGoodsListRes>> queryDistributions(@RequestBody DistributionsQuery req) {
        if (SecurityUtils.getIdentity() == AccountEnum.Identity.MEMBER) {
            req.setChannelId(SecurityUtils.getUpId());
        } else {
            if (req.getChannelId() == null) {
                req.setChannelId(SecurityUtils.getAccountId());
            }
            if (req.getChannelId() != null) {
                req.setStoreId(req.getChannelId());
            }
        }
        if (req.getStoreId() == null) {
            req.setStoreId(req.getChannelId());
        }
        return PlatformResult.success(storeGoodsDomain.queryDistributionsChannel(req));
    }

    /**
     * 查询铺货列表-总平台
     *
     * @param query 查询条件
     * @return 铺货列表
     */
    @PostMapping("/queryDistributionsOverallPlatform")
    public PlatformResult<Page<DistributionGoodsListOPVO>> queryDistributionsOverallPlatform(@RequestBody DistributionsPageQuery query) {
        return PlatformResult.success(storeGoodsDomain.queryDistributionsOverallPlatform(query));
    }

    /**
     * 铺货
     *
     * <p>行为差异: 旧 application 层在铺货成功后取返回的 {@code categoryId} 调
     * {@code CategoryDomain#syncCategory} 同步商户分类; 新 {@code DistributionDomain#goodsDistribution}
     * 返回 {@code void}, 无 categoryId 可用, 故分类同步这一步未接线。</p>
     *
     * @param goodsId 商品ID
     * @return 操作结果
     */
    @PostMapping("/goodsDistribution/{goodsId}")
    @FuncPermission("铺货")
    public PlatformResult<Object> goodsDistribution(@PathVariable Long goodsId) {
        storeGoodsDomain.goodsDistribution(SecurityUtils.getAccountId(), goodsId, false);
        return PlatformResult.success();
    }

    /**
     * 更新商品状态
     *
     * @param req 状态更新请求
     * @return 操作结果
     */
    @PostMapping("/alterGoodsState")
    @FuncPermission("更新商品状态")
    public PlatformResult<Object> alterGoodsState(@RequestBody GoodsStateAlterReq req) {
        req.setChannelId(SecurityUtils.getAccountId());
        if (req.getStoreId() == null) {
            req.setStoreId(SecurityUtils.getAccountId());
        }
        storeGoodsDomain.alterGoodsState(req);
        return PlatformResult.success();
    }

    /**
     * 批量修改商品
     *
     * @param req 批量修改请求
     * @return 操作结果
     */
    @PostMapping("/batchUpdateDistributions")
    @FuncPermission("批量修改商品")
    public PlatformResult<Void> batchUpdateDistributions(@RequestBody DistributionsBatchUpdateReq req) {
        req.setChannelId(SecurityUtils.getAccountId());
        storeGoodsDomain.batchUpdateDistributions(req);
        return PlatformResult.success();
    }

    /**
     * 删除商品
     *
     * @param goodsId 商品ID
     * @return 操作结果
     */
    @PostMapping("/delGoods/{goodsId}")
    @FuncPermission("删除商品")
    public PlatformResult<Void> delGoods(@PathVariable Long goodsId) {
        storeGoodsDomain.delGoods(goodsId);
        return PlatformResult.success();
    }

    /**
     * 恢复商品
     *
     * @param goodsId 商品ID
     * @return 操作结果
     */
    @PostMapping("/recoverGoods/{goodsId}")
    @FuncPermission("恢复商品")
    public PlatformResult<Void> recoverGoods(@PathVariable Long goodsId) {
        storeGoodsDomain.recoverGoods(goodsId);
        return PlatformResult.success();
    }

    /**
     * 商品详情
     */
    @GetMapping("/getDistributionGoodsDetail")
    public PlatformResult<DistributionGoodsDetailRes> getDistributionGoodsDetail(@RequestParam("goodsId") Long goodsId, @RequestParam(value = "storeId", required = false) Long storeId){
        return PlatformResult.success(storeGoodsService.getDistributionGoodsDetail(Opt.ofNullable(storeId).orElse(SecurityUtils.getAccountId()), goodsId));
    }

    /**
     * 批量删除商品
     *
     * @param idListCommand 商品ID列表
     * @return 操作结果
     */
    @PostMapping("/batchDelGoods")
    @FuncPermission("批量删除商品")
    public PlatformResult<Void> batchDelGoods(@RequestBody IdCommand idListCommand) {
        storeGoodsDomain.batchDelGoods(idListCommand.getIdList());
        return PlatformResult.success();
    }

    /**
     * 铺货列表随机查询
     *
     * @param query 查询条件
     * @return 随机铺货列表
     */
    @PostMapping("/randomSelectedGoodsList")
    public PlatformResult<Page<DistributionRandomVO>> randomSelectedGoodsList(@RequestBody DistributionRandomPageQuery query) {
        return PlatformResult.success(storeGoodsDomain.randomSelectedGoodsPage(query));
    }

    /**
     * 获取铺货商品分类
     *
     * @param storeId 门店ID, 不传取当前账号
     * @return 分类列表
     */
    @GetMapping("/getDistributionGoodsCategory")
    public PlatformResult<List<DistributionCategoryVO>> getDistributionGoodsCategory(@RequestParam(value = "storeId", required = false) Long storeId) {
        return PlatformResult.success(storeGoodsDomain.getDistributionGoodsCategory(Opt.ofNullable(storeId).orElse(SecurityUtils.getAccountId())));
    }

    /**
     * 推荐商品
     *
     * @param id 铺货ID
     * @return 操作结果
     */
    @GetMapping("/recommendationGoods")
    @FuncPermission("推荐商品")
    public PlatformResult<Void> recommendationGoods(@RequestParam("id") Long id) {
        storeGoodsDomain.recommendationGoods(id);
        return PlatformResult.success();
    }

    /**
     * 取消推荐商品
     *
     * @param id 铺货ID
     * @return 操作结果
     */
    @GetMapping("/cancelRecommendationGoods")
    @FuncPermission("取消推荐商品")
    public PlatformResult<Void> cancelRecommendationGoods(@RequestParam("id") Long id) {
        storeGoodsDomain.cancelRecommendationGoods(id);
        return PlatformResult.success();
    }

    /**
     * 平台门店上架
     *
     * @param id 铺货ID
     * @return 操作结果
     */
    @GetMapping("/platformStoreListed")
    @FuncPermission("平台门店上架")
    public PlatformResult<Void> platformStoreListed(@RequestParam("id") Long id) {
        storeGoodsDomain.platformStoreListed(id);
        return PlatformResult.success();
    }

    /**
     * 平台门店下架
     *
     * @param id 铺货ID
     * @return 操作结果
     */
    @GetMapping("/platformStoreUnlisted")
    @FuncPermission("平台门店下架")
    public PlatformResult<Void> platformStoreUnlisted(@RequestParam("id") Long id) {
        storeGoodsDomain.platformStoreUnlisted(id);
        return PlatformResult.success();
    }

    /**
     * 查询推荐铺货列表
     *
     * @return 推荐铺货列表
     */
    @GetMapping("/queryRecommendationDistributions")
    public PlatformResult<List<DistributionGoodsDetailRes>> queryRecommendationDistributions() {
        return PlatformResult.success(storeGoodsDomain.queryRecommendationDistributions());
    }

    /**
     * 查询推荐门店列表 (每个门店销量最好的商品, 按销量排序返回10个)
     *
     * @return 推荐门店列表
     */
    @GetMapping("/queryRecommendationStores")
    public PlatformResult<List<DistributionGoodsDetailRes>> queryRecommendationStores() {
        return PlatformResult.success(storeGoodsDomain.queryRecommendationStores());
    }
}
