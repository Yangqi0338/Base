package com.newzkl.platform.base.common.ddd.utils;

import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AutoFillFieldValueConfig 自动填充测试
 */
class AutoFillFieldValueConfigTest {

    /**
     * 测试用 DO, 带 @BusinessCode 字段
     */
    @SuppressWarnings("unused")
    static class DemoDO {
        private Long id;

        @BusinessCode(BusinessType.CCI_ACTIVITY)
        private String businessCode;
        private Long creatorId;
        private ExecutorDTO executor;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getBusinessCode() {
            return businessCode;
        }

        public void setBusinessCode(String businessCode) {
            this.businessCode = businessCode;
        }

        public Long getCreatorId() {
            return creatorId;
        }

        public void setCreatorId(Long creatorId) {
            this.creatorId = creatorId;
        }

        public ExecutorDTO getExecutor() {
            return executor;
        }

        public void setExecutor(ExecutorDTO executor) {
            this.executor = executor;
        }
    }

    @Test
    @DisplayName("MQ 消费等无登录态上下文 insert 不再抛 NO_CLIENT, 业务码照常生成")
    void insertFillGeneratesBusinessCodeWithoutSecurityContext() {
        DemoDO entity = new DemoDO();
        AutoFillFieldValueConfig config = new AutoFillFieldValueConfig();
        MetaObject metaObject = SystemMetaObject.forObject(entity);
        config.insertFill(metaObject);
        assertNotNull(entity.getBusinessCode());
        assertTrue(entity.getBusinessCode().startsWith(BusinessType.CCI_ACTIVITY.getPrefix()));
    }
}
