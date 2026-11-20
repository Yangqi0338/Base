package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.RedemptionCodeDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.RedemptionCodeDO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 兑换码券码仓储实现
 */
@Repository
@RequiredArgsConstructor
public class RedemptionCodeRepositoryImpl extends RepositorySupport implements RedemptionCodeRepository {

    private final RedemptionCodeDAO redemptionCodeDAO;

    @Override
    public void createCodes(List<RedemptionCodeDTO> codes) {
        redemptionCodeDAO.insert(TransferUtils.transfers(codes, RedemptionCodeDO.class));
    }

    @Override
    public Set<String> listExistingCodes(List<String> codes) {
        return redemptionCodeDAO.selectExistingCodes(codes);
    }

    @Override
    public RedemptionCodeDTO detail(Long id) {
        return TransferUtils.transfer(redemptionCodeDAO.selectById(id), RedemptionCodeDTO.class);
    }

    @Override
    public RedemptionCodeDTO detailByCode(String code) {
        return TransferUtils.transfer(redemptionCodeDAO.selectByCode(code), RedemptionCodeDTO.class);
    }

    @Override
    public Page<RedemptionCodeDTO> page(RedemptionCodeQuery req) {
        Page<RedemptionCodeDO> page = redemptionCodeDAO.selectPage(RepositorySupport.page(req),
                redemptionCodeDAO.getLw(req));
        return TransferUtils.transferPage(page, RedemptionCodeDTO.class);
    }

    @Override
    public List<RedemptionCodeDTO> list(RedemptionCodeQuery req) {
        return TransferUtils.transfers(redemptionCodeDAO.selectList(redemptionCodeDAO.getLw(req)),
                RedemptionCodeDTO.class);
    }

    @Override
    public Map<Long, Long> countByBatchIdsAndState(List<Long> batchIds, RedemptionCodeEnum.CodeState state) {
        return redemptionCodeDAO.countByBatchIdsAndState(batchIds, state);
    }

    @Override
    public long countByBatchAndState(Long batchId, RedemptionCodeEnum.CodeState state) {
        return redemptionCodeDAO.countByBatchAndState(batchId, state);
    }

    @Override
    public long countUsedByBatchAndAccount(Long batchId, Long accountId) {
        return redemptionCodeDAO.countUsedByBatchAndAccount(batchId, accountId);
    }

    @Override
    public int use(Long id, Long accountId, String phone, LocalDateTime usedTime) {
        return redemptionCodeDAO.use(id, accountId, phone, usedTime);
    }

    @Override
    public int updateStateByBatch(Long batchId, RedemptionCodeEnum.CodeState target) {
        return redemptionCodeDAO.updateStateByBatch(batchId, target);
    }
}
