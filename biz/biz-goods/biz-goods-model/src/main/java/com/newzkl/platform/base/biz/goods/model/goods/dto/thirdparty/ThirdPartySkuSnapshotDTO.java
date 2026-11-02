package com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 第三方商品 SKU 同步快照
 *
 * <p>只承载外部商品数据, 不包含平台采购价与建议销售价等平台专属字段</p>
 *
 * @author KC
 */
@Data
public class ThirdPartySkuSnapshotDTO implements Serializable {

    /**
     * 外部 SKU ID
     */
    private String outSkuId;

    /**
     * SKU 图片
     */
    private String img;

    /**
     * 规格属性
     */
    private List<SkuSaleAttributeVO> saleAttributes;

    /**
     * 单笔起购数量
     */
    private Integer buyStartQty;

    /**
     * 单位 如 1件
     */
    private String unit;

    /**
     * 渠道快照列表
     */
    private List<ThirdPartySkuChannelSnapshotDTO> channels;
}
