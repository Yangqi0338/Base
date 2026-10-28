package com.newzkl.platform.base.biz.goods.domain.brand.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.IndustryRepository;
import com.newzkl.platform.base.biz.goods.domain.brand.service.IndustryDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.IndustryPageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.IndustryReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.IndustryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 品牌
 *
 * @author fang
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IndustryDomainImpl implements IndustryDomain {

    private final IndustryRepository industryRepository;

    @Override
    public Long industrySave(IndustryReq industryReq) {
        if (industryReq.getId() == null) {
            industryRepository.industrySave(industryReq);
            log.info("[goods][industry] 行业新增完成 industryId={} name={}", industryReq.getId(), industryReq.getName());
        } else {
            industryRepository.industryEdit(industryReq);
            log.info("[goods][industry] 行业更新完成 industryId={} name={}", industryReq.getId(), industryReq.getName());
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
        log.info("[goods][industry] 行业删除完成 count={}", idList == null ? 0 : idList.size());
    }

    @Override
    public Page<IndustryVO> industryPage(IndustryPageQuery query) {
        return industryRepository.queryPage(query);
    }
}
