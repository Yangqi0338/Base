package com.newzkl.platform.base.biz.goods.model.assembler;

import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.IndustryReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.IndustryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * 分类/行业转换器
 *
 * @author KC
 */
@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface CategoryAssembler extends BaseAssembler<IndustryReq, IndustryVO> {

    /**
     * 行业视图转请求 (逆向, BaseAssembler 仅提供 req2VO)
     */
    IndustryReq vo2Req(IndustryVO industryVO);

    /**
     * 分类视图转 API 分类视图
     *
     * <p>CategoryLayerVO 继承 CategoryVO 多出 spuNum/idx/isEnabled/pidList/level/brandIdList,
     * MapStruct 自动忽略。children 由递归方法处理</p>
     */
    ApiCategoryVO category2Api(CategoryLayerVO category);

    /**
     * 分类视图列表转 API 分类视图列表 (递归)
     */
    List<ApiCategoryVO> categoryList2ApiList(List<CategoryLayerVO> categories);
}
