package com.newzkl.platform.base.biz.goods.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.model.res.PlatformTreeNode;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;

/**
 * 直接供货平台的货盘查询
 *
 * <p>兼容原有货盘路径和各平台的商品、分类返回结构</p>
 */
@RestController
@RequestMapping({"/goods", "/platform/pallet"})
@RequiredArgsConstructor
public class PalletController {

    private final ThirdPartyGoodsRecordProcessor goodsProcessor;

    /**
     * 货盘商品分页
     *
     * @param query 商品筛选条件
     * @return 货盘商品分页
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/palletSpuPage")
    public PlatformResult<Page<? extends Serializable>> palletSpuPage(@RequestBody @Validated PalletSpuQuery query) {
        return PlatformResult.success(strategy(query.getPlatformType()).palletSpuPage(query));
    }

    /**
     * 货盘商品详情
     *
     * @param query 含外部商品 ID 的查询条件
     * @return 货盘商品详情
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/palletSpu")
    public PlatformResult<Serializable> palletSpu(@RequestBody PalletSpuQuery query) {
        return PlatformResult.success(strategy(query.getPlatformType()).palletSpu(query));
    }

    /**
     * 货盘分类树
     *
     * @param query 分类筛选条件
     * @return 货盘分类树
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/category/palletCategoryList")
    public PlatformResult<List<? extends PlatformTreeNode<?>>> palletCategoryList(
            @RequestBody @Validated PalletCategoryQuery query) {
        return PlatformResult.success(strategy(query.getPlatformType()).palletCategoryList(query));
    }

    private ThirdPartyGoodsStrategy strategy(String platformType) {
        if (platformType == null) {
            return goodsProcessor.requireStrategy(null);
        }
        for (PlatformTypeEnum source : PlatformTypeEnum.values()) {
            if (source.getPalletCode().equals(platformType) || source.name().equals(platformType)) {
                return goodsProcessor.requireStrategy(source);
            }
        }
        return ThrowsException.exception(BaseErrorCode.PARAM, "不支持的货盘平台");
    }
}
