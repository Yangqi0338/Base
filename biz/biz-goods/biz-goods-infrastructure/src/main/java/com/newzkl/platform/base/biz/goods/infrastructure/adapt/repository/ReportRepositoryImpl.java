package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.report.repository.ReportRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.ReportDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.ReportDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.report.ReportQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.report.ReportRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.report.ReportVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuSimpleVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 报告存储实现
 *
 * @author kc
 */
@Repository
@RequiredArgsConstructor
public class ReportRepositoryImpl extends RepositorySupport implements ReportRepository {

    private final ReportDAO reportDAO;
    private final SpuDAO spuDAO;

    @Override
    public ReportRes report(Long id) {
        ReportDO reportDO = reportDAO.selectById(id);
        if (reportDO == null) {
            return null;
        }
        return TransferUtils.transfer(reportDO, ReportRes::new);
    }

    @Override
    public List<SpuSimpleVO> spuSimpleList(List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return List.of();
        }
        return TransferUtils.transfers(spuDAO.selectByIds(spuIdList), SpuSimpleVO::new);
    }

    @Override
    public int countByQuery(ReportQuery query) {
        return reportDAO.selectCount(reportDAO.getLw(query)).intValue();
    }

    @Override
    public int updateByQuery(ReportVO req, ReportQuery query) {
        BaseLambdaQueryWrapper<ReportDO> lw = reportDAO.getLw(query);
        // 空条件守卫: 无条件时一行不更新, 防全表更新
        if (lw.getExpression().getNormal().isEmpty()) {
            return 0;
        }
        return reportDAO.update(null, lw.toUpdate()
                .set(ReportDO::getName, req.getName())
                .set(ReportDO::getPath, req.getPath()));
    }

    @Override
    public Long insert(ReportVO req) {
        ReportDO reportDO = TransferUtils.transfer(req, ReportDO::new);
        reportDAO.insert(reportDO);
        return reportDO.getId();
    }

    @Override
    public void del(Long id) {
        reportDAO.deleteById(id);
    }

    @Override
    public List<ReportVO> queryList(ReportQuery query) {
        return list(reportDAO, reportDAO.getLw(query), ReportVO.class);
    }

    @Override
    public Page<ReportVO> queryPage(ReportQuery query) {
        return page(reportDAO, query, reportDAO.getLw(query), ReportVO.class);
    }
}
