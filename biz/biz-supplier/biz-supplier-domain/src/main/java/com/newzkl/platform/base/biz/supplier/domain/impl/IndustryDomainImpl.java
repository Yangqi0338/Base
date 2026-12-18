package com.newzkl.platform.base.biz.supplier.domain.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.IndustryRepository;
import com.newzkl.platform.base.biz.supplier.domain.IndustryDomain;
import com.newzkl.platform.base.biz.supplier.model.query.IndustryQuery;
import com.newzkl.platform.base.biz.supplier.model.req.IndustryReq;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行业
 *
 * @author fang
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IndustryDomainImpl implements IndustryDomain {

    private final IndustryRepository industryRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindCategory(Long industryId, Long categoryId, boolean bind) {
        IndustryVO industry = industryRepository.industry(industryId);
        ThrowsException.isNull(industry, BaseErrorCode.NODATA, "行业");
        String current = industry.getCategoryIdList();
        String updated = bind ? BizUtil.addIdString(current, categoryId) : BizUtil.cutIdString(current, categoryId);
        if (!updated.equals(current)) {
            IndustryReq change = new IndustryReq();
            change.setId(industryId);
            change.setCategoryIdList(updated);
            industryRepository.industryEdit(change);
        }
    }

    @Override
    public Long industrySave(IndustryReq industryReq) {
        if (industryReq.getId() == null) {
            industryRepository.industrySave(industryReq);
            log.info("[supplier][industry] 行业新增完成 industryId={} name={}", industryReq.getId(), industryReq.getName());
        } else {
            industryRepository.industryEdit(industryReq);
            log.info("[supplier][industry] 行业更新完成 industryId={} name={}", industryReq.getId(), industryReq.getName());
        }
        return industryReq.getId();
    }

    @Override
    public IndustryVO industry(Long id) {
        return industryRepository.industry(id);
    }

    @Override
    public void industryDelete(List<Long> idList) {
        industryRepository.industryDelete(idList);
        log.info("[supplier][industry] 行业删除完成 count={}", idList == null ? 0 : idList.size());
    }

    @Override
    public Page<IndustryVO> industryPage(IndustryQuery query) {
        return industryRepository.queryPage(query);
    }
}
