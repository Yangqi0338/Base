package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货盘选品请求，兼容平铺商品和带 spu 节点的货盘详情
 */
@Getter
@Setter
public class PalletSelectCommand {
    /** 货盘详情中的商品信息 */
    private PalletSelectCommand spu;

    /** 平铺商品字段及详情外层的 SKU 列表 */
    @JsonUnwrapped
    private SpuVO fields = new SpuVO();

    /** 货盘视频地址，旧版货盘使用逗号分隔的字符串 */
    private VideoUrls video;

    /** 销售属性 */
    @JsonAlias("saleAttributeList")
    private List<SpuAttributeVO> spuSaleAttributeList;

    /** 参数属性 */
    @JsonAlias("paramAttributeList")
    private List<SpuAttributeVO> spuParamAttributeList;

    /**
     * 将详情外层的 SKU 与对应的商品信息合并
     *
     * @return 用于本地建品的商品信息
     */
    public SpuVO product() {
        PalletSelectCommand source = spu == null ? this : spu;
        SpuVO product = source.fields;
        if (fields.getSkuList() != null) {
            product.setSkuList(fields.getSkuList());
        }
        product.setSpuSaleAttributeList(source.spuSaleAttributeList);
        product.setSpuParamAttributeList(source.spuParamAttributeList);
        return product;
    }

    /**
     * 读取商品视频，避免经由展示字段将多条地址合并成一条
     *
     * @return 货盘视频地址列表
     */
    public List<String> videos() {
        VideoUrls urls = spu == null ? video : spu.video;
        return urls == null ? null : urls.values();
    }

    /**
     * 仅拆分旧版字符串，数组内的单个地址可以包含逗号
     *
     * @param values 视频地址列表
     */
    public record VideoUrls(List<String> values) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        public VideoUrls {
        }

        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        public VideoUrls(String value) {
            this(StrUtil.split(value, ','));
        }
    }
}
