package com.newzkl.platform.base.biz.supplier.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.IndustryRepository;
import com.newzkl.platform.base.biz.supplier.infrastructure.dao.IndustryDAO;
import com.newzkl.platform.base.biz.supplier.infrastructure.entity.IndustryDO;
import com.newzkl.platform.base.biz.supplier.model.query.IndustryQuery;
import com.newzkl.platform.base.biz.supplier.model.req.IndustryReq;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
    public List<IndustryVO> listByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return TransferUtils.transfers(industryDAO.selectByIds(ids), IndustryVO.class);
    }

    @Override
    public Page<IndustryVO> queryPage(IndustryQuery industryQuery) {
        Page<IndustryDO> page = industryDAO.selectPage(RepositorySupport.page(industryQuery),
                industryDAO.getLw(industryQuery));
        return TransferUtils.transferPage(page, IndustryVO.class);
    }
}
