package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 生图任务算力结算测试
 *
 * <p>预扣与返还都以任务冻结的算力快照为准, 返还不得按返还时点单价或比例重算</p>
 *
 * @author KC
 */
@DisplayName("生图算力结算")
class AiImageSettlementDomainTest {

    @Test
    @DisplayName("预扣: 按入参算力扣减, 关联任务号")
    void reserve_shouldDeductGivenComputing() {
        AiTaskRepository repository = mock(AiTaskRepository.class);
        AiWalletApi walletApi = mock(AiWalletApi.class);
        AiImageSettlementDomain settlement = new AiImageSettlementDomain(repository, walletApi);
        AiTaskDTO task = task(150L);

        settlement.reserve(task, 150L);

        verify(repository).save(task);
        verify(walletApi).deduct(task.getAccountId(), 150L, task.getTaskNo(), "场景图");
    }

    @Test
    @DisplayName("失败返还: 直接读取任务冻结算力快照")
    void failAndRefund_shouldRefundFrozenSnapshot() {
        AiTaskRepository repository = mock(AiTaskRepository.class);
        AiWalletApi walletApi = mock(AiWalletApi.class);
        AiImageSettlementDomain settlement = new AiImageSettlementDomain(repository, walletApi);
        AiTaskDTO task = task(150L);
        org.mockito.Mockito.when(repository.updateFailed(task.getTaskNo(), null, "boom")).thenReturn(1);

        settlement.failAndRefund(task, null, "boom");

        verify(walletApi).refund(task.getAccountId(), 150L, task.getTaskNo(), "场景图");
    }

    @Test
    @DisplayName("并发已流转: 不重复返还")
    void failAndRefund_shouldNotRefundWhenAlreadyMoved() {
        AiTaskRepository repository = mock(AiTaskRepository.class);
        AiWalletApi walletApi = mock(AiWalletApi.class);
        AiImageSettlementDomain settlement = new AiImageSettlementDomain(repository, walletApi);
        AiTaskDTO task = task(150L);
        org.mockito.Mockito.when(repository.updateFailed(task.getTaskNo(), null, "boom")).thenReturn(0);

        settlement.failAndRefund(task, null, "boom");

        org.mockito.Mockito.verify(walletApi, org.mockito.Mockito.never())
                .refund(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    /**
     * 构造任务
     *
     * @param cost 冻结算力
     * @return 任务
     */
    private static AiTaskDTO task(Long cost) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("T1");
        task.setAccountId(90001L);
        task.setScene(AiEnum.ModelSceneCode.SCENE.name());
        task.setCost(cost);
        return task;
    }
}
