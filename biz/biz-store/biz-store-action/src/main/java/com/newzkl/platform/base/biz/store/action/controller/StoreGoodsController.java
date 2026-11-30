package com.newzkl.platform.base.biz.store.action.controller;

import com.newzkl.platform.base.biz.store.application.service.StoreGoodsTagService;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Opt;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsBindVideoReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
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
    private final StoreGoodsTagService tagService;

    /**
     * 查询铺货列表-渠道商
     *
     * <p>数据范围按登录身份收敛:</p>
     * <ul>
     *   <li>脉脉通渠道商端 ({@link AccountEnum.Identity#MMT_CHANNEL}): 可查询全部门店商品,
     *       不按当前账号强制限定 channelId / storeId, 请求已带的条件照常生效;</li>
     *   <li>会员 ({@link AccountEnum.Identity#MEMBER}): 查上级渠道商 (upId) 名下的门店商品;</li>
     *   <li>其余身份: 只能查自己名下的门店商品。</li>
     * </ul>
     *
     * @param query 查询条件
     * @return 铺货列表
     */
    @ChainEvidenceView
    @PostMapping("/queryDistributions")
    @ChainEvidenceView
    public PlatformResult<Page<StoreGoodsRes>> queryDistributions(@RequestBody StoreGoodsQuery query) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        // MMT_CHANNEL 端可视全部门店商品, 不按登录账号收敛数据范围
        if (AccountEnum.Client.MMT_CHANNEL != SecurityUtils.getClient()) {
            // 其余身份强制收敛: 会员取上级渠道商 upId, 其他身份取自身账号, 不信任入参里的渠道商维度
            Long channelId = query.getChannelId();
            if (AccountEnum.Identity.MEMBER == identity && channelId == null){
                channelId = SecurityUtils.getUpId();
            }
            if (AccountEnum.Identity.MEMBER != identity) {
                channelId = SecurityUtils.getAccountId();
            }
            query.setChannelId(channelId);
            if (CollUtil.isEmpty(query.getStoreIds())) {
                query.setStoreId(channelId);
            }
        }
        return PlatformResult.success(tagService.fill(storeGoodsDomain.queryDistributions(query)));
    }

    /**
     * 铺货
     *
     * @param goodsId 商品ID
     * @return 操作结果
     */
    @PostMapping("/goodsDistribution/{goodsId}")
    @FuncPermission("铺货")
    public PlatformResult<Object> goodsDistribution(@PathVariable Long goodsId) {
        storeGoodsDomain.goodsDistribution(SecurityUtils.getAccountId(), goodsId);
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
    public PlatformResult<Void> batchUpdateDistributions(@RequestBody StoreGoodsUpdateAggReq req) {
        req.setChannelId(SecurityUtils.getAccountId());
        storeGoodsDomain.updateAgg(req);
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
     * 商品详情
     *
     * <p>带 activityId 时回填活动奖励金额 (CCI/金豆余额), 与活动专区商品卡同口径;
     * 出参含商品存证链信息, 由知链存证切面注入</p>
     *
     * @param goodsId 商品ID
     * @param storeId 门店ID, 可空 (MMT 渠道端外的客户端缺省取当前账号)
     * @param activityId CCI 分销活动ID, 可空 (不填则不处理奖励金额字段)
     */
    @ChainEvidenceView
    @GetMapping("/getDistributionGoodsDetail")
    @ChainEvidenceView
    public PlatformResult<DistributionGoodsDetailRes> getDistributionGoodsDetail(@RequestParam("goodsId") Long goodsId,
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "activityId", required = false) Long activityId){
        if (AccountEnum.Client.MMT_CHANNEL != SecurityUtils.getClient()) {
            storeId = Opt.ofNullable(storeId).orElse(SecurityUtils.getAccountId());
        }
        return PlatformResult.success(storeGoodsService.getDistributionGoodsDetail(storeId, goodsId, activityId));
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
    @ChainEvidenceView
    @PostMapping("/randomSelectedGoodsList")
    public PlatformResult<Page<DistributionRandomVO>> randomSelectedGoodsList(@RequestBody DistributionRandomQuery query) {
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
     *
     *
     * @return 推荐门店列表
     */
    @GetMapping("/queryRecommendationStores")
    public PlatformResult<List<DistributionGoodsDetailRes>> queryRecommendationStores() {
        return PlatformResult.success(storeGoodsDomain.queryRecommendationStores());
    }

    /**
     * 查询门店随机商品
     *
     * @return 随机商品列表
     */
    @GetMapping("/queryRandomDistribution")
    public PlatformResult<List<StoreGoodsRes>> queryRandomDistribution(@RequestBody StoreGoodsQuery query) {
        if (CollUtil.isEmpty(query.getStoreIds())) {
            query.setStoreId(SecurityUtils.getAccountId());
        }
        return PlatformResult.success(storeGoodsDomain.queryRandomDistribution(query));
    }

    /**
     * 门店商品关联营销视频
     *
     * @param req 关联请求
     * @return 成功结果
     */
    @PostMapping("/bindVideo")
    public PlatformResult<Void> bindVideo(@Validated @RequestBody StoreGoodsBindVideoReq req) {
        Long channelId = SecurityUtils.getAccountId();
        storeGoodsDomain.bindVideo(channelId, req.getStoreGoodsId(), req.getMaterialId(), req.getVideoCategoryId());
        return PlatformResult.success();
    }
}
