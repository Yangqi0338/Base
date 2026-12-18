package com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 第三方商品同步快照
 *
 * <p>承载第三方平台商品展示信息与 SKU 通道快照, 供商品域按白名单同步到本地商品</p>
 *
 * @author KC
 */
@Data
public class ThirdPartyGoodsSnapshotDTO implements Serializable {

    /**
     * 外部商品ID
     */
    private String outSpuId;

    /** 直接供货平台，区别于 SKU 的价格渠道。 */
    private PlatformTypeEnum platformType;

    /**
     * 外部商品上下架状态 0 已上架 1 已下架
     */
    private PalletGoodsEnum.OutState outState;

    /**
     * 外部商品是否删除 0 否 1 是
     */
    private CommonEnum.YesOrNo isDelete;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品原始标题
     */
    private String originalName;

    /**
     * 图片数组
     */
    private List<String> imageList;

    /**
     * 图文详情 HTML
     */
    private String richDesc;

    /**
     * 商品卖点
     */
    private List<String> sellingPoints;

    /**
     * SKU 快照列表
     */
    private List<ThirdPartySkuSnapshotDTO> skuList;
}
