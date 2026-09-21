package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;

import java.util.List;

/**
 * 商品索引源出站端口（索引所需商品数据由 infrastructure 跨域取数并映射）
 *
 * @author KC
 */
public interface SpuIndexSourceApi {

    /**
     * 按 SPU 主键批量取索引源
     *
     * @param spuIds SPU 主键列表
     * @return 索引文档列表，无匹配返回空列表
     */
    List<SpuPostDocument> listBySpuIds(List<Long> spuIds);
}