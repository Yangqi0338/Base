package com.newzkl.platform.base.common.ddd.action.validate;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * CommonUtil 动态字段校验测试
 *
 * @author KC
 */
class CommonUtilValidateTest {

    /**
     * id 为空: 注解校验后补动态检查, 业务名取类 Javadoc
     */
    @Test
    void emptyIdUsesClassLabel() {
        BaseReq req = new BaseReq();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> CommonUtil.validate(req, BaseReq::getId));
        assertEquals(BaseErrorCode.PARAM.getCode(), ex.getCode());
        assertEquals("[基础视图ID]不能为空", ex.getMessage());
    }

    /**
     * 空白串: 按空处理
     */
    @Test
    void blankTextIsRejected() {
        LocalReq req = new LocalReq();
        req.setName("  ");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> CommonUtil.validate(req, LocalReq::getName));
        assertEquals(BaseErrorCode.PARAM.getCode(), ex.getCode());
        assertEquals("不能为空", ex.getMessage().substring(ex.getMessage().indexOf(']') + 1));
    }

    /**
     * 测试用请求对象
     */
    static class LocalReq {

        /**
         * 名称
         */
        private String name;

        /**
         * 明细
         */
        private List<String> items;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public List<String> getItems() {
            return items;
        }

        public void setItems(List<String> items) {
            this.items = items;
        }
    }
}
