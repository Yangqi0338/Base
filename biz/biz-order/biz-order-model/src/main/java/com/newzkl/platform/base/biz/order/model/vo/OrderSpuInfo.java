package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单 SPU 快照信息
 * <p>
 * SpuOrder 层裁撤后, 商品(SPU)/规格(SKU)冗余信息内嵌进 SkuOrder
 */
@Data
public class OrderSpuInfo implements Serializable {
    /**
     * 下单时完整标签，外部响应须按当前身份投影
     */
    private List<DisplayTagVO> tags = List.of();

    /**
     * id
     */
    private String id;

    /**
     * 解析平台商品主键
     *
     * <p>历史订单快照的 id 可能为空或非数字, 解析失败时返回空, 由调用方跳过标签</p>
     *
     * @return 平台商品主键, 无法解析时为空
     */
    public Long numericId() {
        if (id == null || id.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * 名称
     */
    private String name;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 供应商名称
     */
    private String supplierName;

    /**
     * 主图
     */
    private String img;

    /**
     * 销售属性
     */
    private List<String> saleAttribute;

    /**
     * 供货价
     */
    private Money supplierPrice;

    /**
     * 采购价
     */
    private Money salePrice;

    /**
     * 铺货价
     */
    private Money storePrice;

    /**
     * 渠道类型
     */
    private SpuEnum.ChannelType channelType;

    /**
     * 订单来源平台
     */
    private ThirdPartyOrderEnum.PlatformTypeEnum platformType;

    /**
     * 外部Id
     */
    private String outId;
}
