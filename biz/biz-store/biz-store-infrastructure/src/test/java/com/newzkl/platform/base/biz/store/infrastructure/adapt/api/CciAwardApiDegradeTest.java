package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.model.vo.CciAwardVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * CCI 奖励跨域适配降级测试
 *
 * <p>插件缺席场景: {@code @RpcReference} 字段单测环境自然为 null, 展示侧应静默降级为不可用 (无角标), 不抛异常</p>
 *
 * @author noah
 */
class CciAwardApiDegradeTest {

    @Test
    @DisplayName("活动插件缺席: cciAward 返回不可用空奖励, 不抛异常")
    void cciAwardShouldDegradeToUnusableWhenFacadeAbsent() {
        CciAwardApiImpl api = new CciAwardApiImpl();

        CciAwardVO award = api.cciAward(1L, 2L, Money.of("10"));

        assertFalse(award.isUsable(), "facade 为 null 应降级为不可用而非 NPE");
    }
}
