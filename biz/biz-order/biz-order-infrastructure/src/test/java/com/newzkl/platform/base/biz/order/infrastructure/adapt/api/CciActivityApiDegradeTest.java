package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityBindDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CCI 活动端口降级测试 (插件缺席)
 *
 * <p>活动插件 plugin-activity 未装配时 @RpcReference (required=false) 解析不到 provider, facade 字段为 null;
 * 四个端口方法必须静默降级: 校验→不可用、发放→0、绑定→no-op、读取→空集, 订单链路按"无活动"自洽运行</p>
 *
 * @author noah
 */
@DisplayName("CCI 活动端口插件缺席降级")
class CciActivityApiDegradeTest {

    /**
     * 构造未注入 facade 的端口实现 (单元环境 @RpcReference 不装配, 字段保持 null)
     */
    private CciActivityApiImpl api() {
        return new CciActivityApiImpl();
    }

    @Test
    @DisplayName("① 校验降级: facade 缺席返回 usable=false, 不抛异常")
    void checkAndSnapshotDegradesToUnusable() {
        CciActivityCheckRes res = api().checkAndSnapshot(new CciActivityCheckQuery());

        assertFalse(Boolean.TRUE.equals(res.getUsable()));
    }

    @Test
    @DisplayName("② 分佣发放降级: facade 缺席返回 0, 不抛异常")
    void grantCommissionsDegradesToZero() {
        assertEquals(0, api().grantCommissions(88001L));
    }

    @Test
    @DisplayName("③ 绑定降级: facade 缺席 no-op, 不抛异常")
    void bindOrderActivityDegradesToNoOp() {
        assertDoesNotThrow(() -> api().bindOrderActivity(CciOrderActivityBindDTO.of(
                88001L, 3001L, CciActivityEnum.SettleNode.PAY_FINISH, List.of(), null)));
    }

    @Test
    @DisplayName("④ 读取降级: facade 缺席返回空集, 不抛异常")
    void listOrderActivityDegradesToEmpty() {
        List<CciOrderActivityDTO> result = api().listOrderActivity(List.of(88001L, 88002L));

        assertTrue(result.isEmpty());
    }
}
