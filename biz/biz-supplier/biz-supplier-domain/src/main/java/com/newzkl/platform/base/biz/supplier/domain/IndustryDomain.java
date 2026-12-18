package com.newzkl.platform.base.biz.supplier.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.model.query.IndustryQuery;
import com.newzkl.platform.base.biz.supplier.model.req.IndustryReq;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;

import java.util.List;

/**
 * 行业
 *
 * @author fang
 */
public interface IndustryDomain {

    /** 绑定或解绑行业下的分类。 */
    void bindCategory(Long industryId, Long categoryId, boolean bind);

    /**
     * 行业保存
     *
     * @param industryReq
     * @return
     */
    Long industrySave(IndustryReq industryReq);

    /**
     * 行业详情
     *
     * @param id
     * @return
     */
    IndustryVO industry(Long id);

    /**
     * 行业删除
     *
     * @param idList
     */
    void industryDelete(List<Long> idList);

    /**
     * 行业分页
     */
    Page<IndustryVO> industryPage(IndustryQuery industryQuery);

}
