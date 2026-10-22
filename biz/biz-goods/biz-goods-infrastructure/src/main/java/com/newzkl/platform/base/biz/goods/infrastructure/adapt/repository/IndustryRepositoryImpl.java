package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.IndustryRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.IndustryDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.IndustryDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.IndustryPageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.IndustryReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.IndustryVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 行业仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class IndustryRepositoryImpl extends RepositorySupport implements IndustryRepository {

    private final IndustryDAO industryDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void industrySave(IndustryReq req) {
        IndustryDO industryDO = TransferUtils.transfer(req, IndustryDO::new);
        industryDAO.insert(industryDO);
        // 回填自增/雪花主键, 领域层 industrySave 依赖 req.getId() 作返回值
        req.setId(industryDO.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void industryDelete(List<Long> idList) {
        industryDAO.deleteByIds(idList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void industryEdit(IndustryReq req) {
        industryDAO.updateById(TransferUtils.transfer(req, IndustryDO::new));
    }

    @Override
    public IndustryVO industry(Long id) {
        return TransferUtils.transfer(industryDAO.selectById(id), IndustryVO.class);
    }

    @Override
    public List<String> categoryIdListById(List<Long> industryIdList) {
        if (CollUtil.isEmpty(industryIdList)) {
            // 无入参时不能落到无条件全表查询
            return new ArrayList<>();
        }
        return listByIds2OneField(industryDAO, industryIdList, IndustryDO::getCategoryIdList);
    }

    @Override
    public Page<IndustryVO> queryPage(IndustryPageQuery industryQuery) {
        Page<IndustryDO> page = industryDAO.selectPage(RepositorySupport.page(industryQuery),
                industryDAO.getLw(industryQuery));
        return TransferUtils.transferPage(page, IndustryVO.class);
    }
}
