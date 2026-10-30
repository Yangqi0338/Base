package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiVideoQuotaRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiVideoSlotDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiVideoSlotDO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoRuntimeConfigDTO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 视频生成额度持久化实现
 */
@Repository
@RequiredArgsConstructor
public class AiVideoQuotaRepositoryImpl extends RepositorySupport implements AiVideoQuotaRepository {

    private final AiVideoSlotDAO slotDAO;

    @Override
    public int countHeld() {
        return slotDAO.countHeld();
    }

    @Override
    public boolean hold(String taskNo) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("视频槽位必须在事务内预占");
        }
        for (int slotNo = 1; slotNo <= AiVideoRuntimeConfigDTO.GLOBAL_LIMIT; slotNo++) {
            AiVideoSlotDO slot = new AiVideoSlotDO();
            slot.setTaskNo(taskNo);
            slot.setReleased(0);
            slot.setSlotNo(slotNo);
            try {
                if (slotDAO.insert(slot) == 1) {
                    return true;
                }
            } catch (DuplicateKeyException ignored) {
                continue;
            }
        }
        return false;
    }

    @Override
    public boolean release(String taskNo) {
        return slotDAO.release(taskNo) == 1;
    }
}
