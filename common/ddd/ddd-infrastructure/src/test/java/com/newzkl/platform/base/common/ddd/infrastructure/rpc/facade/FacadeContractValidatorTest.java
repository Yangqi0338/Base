package com.newzkl.platform.base.common.ddd.infrastructure.rpc.facade;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.FacadeContractValidator;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * facade 契约校验器单测
 *
 * @author KC
 */
class FacadeContractValidatorTest {

    @Test
    void isFacadeOnlyMatchesFacadePackageInterface() {
        assertTrue(FacadeContractValidator.isFacade(GoodFacade.class));
        assertFalse(FacadeContractValidator.isFacade(GoodReq.class));
        assertFalse(FacadeContractValidator.isFacade(Runnable.class));
    }

    @Test
    void compliantSignaturePasses() {
        assertNull(FacadeContractValidator.signatureViolation(GoodFacade.class));
    }

    @Test
    void basicTypeParamsReportedWithAllViolationsOnce() {
        String violation = FacadeContractValidator.signatureViolation(BadFacade.class);
        assertTrue(violation.contains("byId#arg0"));
        assertTrue(violation.contains("byIds#arg0"));
        assertTrue(violation.contains("byState#arg0"));
        assertTrue(violation.contains("byPlain#arg0"));
        assertTrue(violation.contains("mixed#arg0"));
        assertFalse(violation.contains("mixed#arg1"));
        assertNull(FacadeContractValidator.signatureViolation(BadFacade.class));
    }

    @Test
    void injectionWithoutRpcReferenceReported() throws NoSuchFieldException {
        assertTrue(FacadeContractValidator.injectionViolation("holder",
                Holder.class.getDeclaredField("autowired")).contains("必须使用 @RpcReference 注入"));
        assertNull(FacadeContractValidator.injectionViolation("holder",
                Holder.class.getDeclaredField("referenced")));
        assertNull(FacadeContractValidator.injectionViolation("holder",
                Holder.class.getDeclaredField("other")));
    }

    @Test
    void validateArgsChecksObjectAndCollectionElements() {
        GoodReq valid = new GoodReq();
        valid.setId(1L);
        GoodReq invalid = new GoodReq();
        assertDoesNotThrow(() -> FacadeContractValidator.validateArgs(new Object[]{valid}));
        assertDoesNotThrow(() -> FacadeContractValidator.validateArgs(null));
        assertDoesNotThrow(() -> FacadeContractValidator.validateArgs(new Object[]{null}));
        assertThrows(BusinessException.class, () -> FacadeContractValidator.validateArgs(new Object[]{invalid}));
        assertThrows(BusinessException.class,
                () -> FacadeContractValidator.validateArgs(new Object[]{List.of(valid, invalid)}));
    }

    /**
     * 合规 facade
     */
    interface GoodFacade {

        GoodReq byReq(GoodReq req);

        void byList(List<GoodReq> reqList);

        boolean noArg();
    }

    /**
     * 违规 facade
     */
    interface BadFacade {

        void byId(Long id);

        void byIds(List<Long> ids);

        void byState(State state);

        void byPlain(PlainReq req);

        void mixed(Long id, GoodReq req);
    }

    /**
     * 合规入参
     */
    @Data
    static class GoodReq implements Serializable {

        /**
         * 主键
         */
        @NotNull(message = "id不能为空")
        private Long id;
    }

    /**
     * 未实现 Serializable 的入参
     */
    static class PlainReq {
    }

    /**
     * 测试枚举
     */
    enum State {
        ON
    }

    /**
     * 注入方式样例
     */
    static class Holder {

        private GoodFacade autowired;

        @RpcReference
        private GoodFacade referenced;

        private Runnable other;
    }
}
