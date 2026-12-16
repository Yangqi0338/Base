package com.newzkl.platform.base.biz.supplier.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.model.query.IndustryQuery;
import com.newzkl.platform.base.biz.supplier.model.req.IndustryReq;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;

import java.util.List;

/**
* 行业
* @author fang
*/
public interface IndustryRepository {

    void industrySave(IndustryReq req);

    void industryDelete(List<Long> idList);

    void industryEdit(IndustryReq req);

    IndustryVO industry(Long id);

    /** 按主键批量查询供应商所属行业。 */
    List<IndustryVO> listByIds(List<Long> ids);

    Page<IndustryVO> queryPage(IndustryQuery industryQuery);

}
