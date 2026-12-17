package com.newzkl.platform.base.biz.goods.action.controller;

import com.newzkl.platform.base.biz.goods.application.service.SpuTagQueryService;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuReq;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.action.cmd.SpuCmd;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuPurchasePriceUpdateCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuVideoBindCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuStockAddCommand;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuStateCountRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.MarketSimpleSpuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.PalletSelectCommand;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * 商品-商品库控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("/goods/spu")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("商品管理")
public class SpuController {

    private final SpuDomain spuDomain;
    private final SpuAssembler spuAssembler;
    private final SpuService spuService;
    private final GoodsQueryService goodsQueryService;
    private final SpuTagQueryService tagQueryService;

    @Autowired(required = false)
    private TenantChannelPolicy tenantChannelPolicy;

    /** 市场候选条件由部署侧决定，A 侧没有平台复审列。 */
    private void prepareMarketQuery(SpuQuery query) {
        query.setState(SpuEnum.State.SALE);
        query.setPlatformAuditFlag(tenantChannelPolicy == null ? null : CommonEnum.YesOrNo.YES);
    }

    /**
     * 平台修改采购价
     *
     * <p>仅供应商商品，且仅平台下架、在售、供应商下架状态可改；单 SPU、部分 SKU 提交，
     * 未提交的 SKU 保持原价。</p>
     *
     * @param command 采购价修改命令
     * @return 空结果
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("purchasePriceUpdate")
    @FuncPermission("修改采购价")
    public PlatformResult<Void> purchasePriceUpdate(
            @Validated @RequestBody SpuPurchasePriceUpdateCommand command) {
        spuDomain.updatePurchasePrice(command);
        return PlatformResult.success();
    }

    /**
     * 创建商品
     * @param req 商品请求
     * @return 商品主键
     */
    @RoleLimit({AccountEnum.Identity.SUPPLIER})
    @PostMapping("spuCreate")
    @FuncPermission("创建商品")
    public PlatformResult<Long> spuCreate(@Validated @RequestBody SpuReq req) {
        for (SkuReq skuDTO : req.getSkuList()) {
            ThrowsException.isTrue(skuDTO.getSupplyPrice() == null || skuDTO.getSupplyPrice().isNull(), BaseErrorCode.PARAM, "缺少供货价");
        }
        req.setIdentity(SecurityUtils.getIdentity());
        req.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(spuDomain.spuCreate(req));
    }

    /**
     * 商品上下架
     *
     * @param upCommand 上下架命令
     * @return 空结果
     */
    @PostMapping("spuUp")
    @FuncPermission("商品上下架")
    public PlatformResult<Long> spuUp(@Validated @RequestBody SpuCmd.UpCommand upCommand) {
        spuDomain.spuUp(upCommand.getEnable(), upCommand.getSpuIdList());
        return PlatformResult.success();
    }

    /**
     * 修改商品
     *
     * @param req 商品请求
     * @return 空结果
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("spuUpdate")
    @FuncPermission("修改商品")
    public PlatformResult<Void> spuUpdate(@Validated @RequestBody SpuReq req) {
        ThrowsException.isTrue(req.getId() == null, BaseErrorCode.PARAM, "请求参数不合法");
        req.setState(null);
        req.setIdentity(SecurityUtils.getIdentity());
        req.setAccountId(SecurityUtils.getAccountId());
        spuDomain.spuUpdate(req);
        return PlatformResult.success();
    }

    /**
     * 追加绑定商品素材视频
     *
     * @param command 商品主键与素材视频列表，空列表不修改绑定
     * @return 空结果
     */
    @RoleLimit({AccountEnum.Identity.SUPPLIER})
    @PostMapping("video/bind")
    @FuncPermission("修改商品")
    public PlatformResult<Void> videoBind(@Validated @RequestBody SpuVideoBindCommand command) {
        spuDomain.appendSpuVideos(SecurityUtils.getAccountId(), command.getSpuId(), command.getVideo());
        return PlatformResult.success();
    }

    /**
     * 货盘商品审核
     *
     * @param spuVO 商品详情及调整后的 SKU 价格
     * @return 空结果
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("palletSpuAudit")
    @FuncPermission("修改商品")
    public PlatformResult<Void> palletSpuEdit(@RequestBody SpuVO spuVO) {
        ThrowsException.isTrue(spuVO.getId() == null, BaseErrorCode.PARAM, "请求参数不合法");
        SpuDTO spuDTO = spuAssembler.vo2DTO(spuVO);
        spuDTO.setState(SpuEnum.State.PLATFORM_DOWN);
        // 编码由后端持有, 不接受入参覆盖
        spuDTO.setCode(null);
        if (spuDTO.getSkuList() != null) {
            spuDTO.getSkuList().forEach(skuDTO -> skuDTO.setCode(null));
        }
        spuDomain.spuPreUpdate(spuDTO);
        return PlatformResult.success();
    }

    /**
     * 删除商品
     *
     * <p>仅供应商可删除, 平台不支持。</p>
     *
     * @param idList 主键列表命令
     * @return 空结果
     */
    @PostMapping("spuDelete")
    @FuncPermission("删除商品")
    @RoleLimit({AccountEnum.Identity.SUPPLIER})
    public PlatformResult<Void> spuDelete(@RequestBody IdCommand idList) {
        spuDomain.spuDelete(idList.getIdList());
        return PlatformResult.success();
    }

    /**
     * 商品详情
     *
     * <p>用户裁决 (94): 供应商名称不做脱敏, 各端一致回显 {@code expand.accountName} 快照。</p>
     *
     * @param id            商品主键
     * @param needExtraInfo 是否需要额外信息
     * @return 商品详情
     */
    @ChainEvidenceView
    @GetMapping("spu")
    public PlatformResult<SpuVO> spu(@RequestParam("id") Long id,
                                    @RequestParam(value = "needExtraInfo", required = false, defaultValue = "false") Boolean needExtraInfo) {
        // 走应用层组装, 带出 sku / 销售属性 / 参数属性 / 视频等关联数据
        return PlatformResult.success(goodsQueryService.spuVO(id, needExtraInfo));
    }

    /**
     * 商品分页
     *
     * <p>供应商与渠道商仅可见自身商品。</p>
     *
     * @param spuQuery 商品查询条件
     * @return 商品分页
     */
    @ChainEvidenceView
    @PostMapping("spuPage")
    public PlatformResult<Page<SpuVO>> spuPageVOList(@RequestBody SpuQuery spuQuery) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (AccountEnum.Identity.SUPPLIER == identity
                || AccountEnum.Identity.CHANNEL == identity) {
            spuQuery.setAccountId(SecurityUtils.getAccountId());
            spuQuery.setIdentity(identity);
        }
        return PlatformResult.success(tagQueryService.fill(spuDomain.querySpuPage(spuQuery)));
    }

    /**
     * SKU 列表
     *
     * @param skuQuery SKU 查询条件
     * @return SKU 列表
     */
    @PostMapping("skuList")
    @ApiPending
    public PlatformResult<List<SkuVO>> skuPageVOList(@RequestBody SkuQuery skuQuery) {
        return PlatformResult.success(spuDomain.skuVOList(skuQuery));
    }

    /**
     * 货盘选品
     *
     * <p>仅平台角色可用, 落库为外部供应链商品草稿。</p>
     *
     * @param command 货盘选品请求
     * @return 商品主键
     */
    @PostMapping("/palletSelectGoods")
    @FuncPermission("货盘选品")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Long> palletSelectGoods(@RequestBody PalletSelectCommand command) {
        return PlatformResult.success(spuService.palletSelectGoods(command));
    }

    /**
     * 选品市场查询全量商品
     *
     * <p>固定只查在售商品。</p>
     *
     * @param spuQuery 商品查询条件
     * @return 商品分页
     */
    @PostMapping("marketQueryAllSpu")
    public PlatformResult<Page<SpuVO>> marketQueryAllSpu(@RequestBody SpuQuery spuQuery) {
        prepareMarketQuery(spuQuery);
        return PlatformResult.success(tagQueryService.fill(spuDomain.querySpuPage(spuQuery)));
    }

    /**
     * 选品市场查询全量商品-简化
     *
     * <p>固定只查在售商品, 出参仅保留编码/名称/图片与铺货标识。</p>
     *
     * @param spuQuery 商品查询条件
     * @return 简化商品分页
     */
    @PostMapping("marketSearchAllSpu")
    public PlatformResult<Page<MarketSimpleSpuVO>> marketSearchAllSpu(@RequestBody SpuQuery spuQuery) {
        prepareMarketQuery(spuQuery);
        return PlatformResult.success(TransferUtils.transferPage(
                tagQueryService.fill(spuDomain.querySpuPage(spuQuery)), MarketSimpleSpuVO.class));
    }

    /**
     * 统计当前供应商全部 SPU 的销售状态数量
     *
     * @return 全量状态计数，未命中状态数量为 0
     */
    @PostMapping("spuCount")
    @RoleLimit({AccountEnum.Identity.SUPPLIER})
    public PlatformResult<List<SpuStateCountRes>> spuCount() {
        return PlatformResult.success(spuDomain.spuStateCounts(SecurityUtils.getAccountId()));
    }

    /**
     * 追加 SKU 库存
     *
     * <p>仅供应商角色可调用；会订货等三方货盘商品库存由 API 同步，不在此接口维护。</p>
     */
    @PostMapping("skuStockAdd")
    @RoleLimit({AccountEnum.Identity.SUPPLIER})
    @FuncPermission("追加商品库存")
    public PlatformResult<Void> skuStockAdd(@Validated @RequestBody SkuStockAddCommand cmd) {
        spuDomain.addStock(cmd.getSkuId(), cmd.getQuantity(), SecurityUtils.getAccountId());
        return PlatformResult.success();
    }
}
