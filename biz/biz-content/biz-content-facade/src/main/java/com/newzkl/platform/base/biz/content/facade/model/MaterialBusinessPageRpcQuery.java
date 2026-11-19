package com.newzkl.platform.base.biz.content.facade.model;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 素材业务分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialBusinessPageRpcQuery extends BizPageQuery {

    /**
     * 供应商账号
     * @ext 由调用方从登录上下文注入，请求中的其他账号会被覆盖
     */
    private Long supplierId;

    /**
     * 媒体类型
     */
    @NotNull
    private MaterialEnum.MediaType mediaType;

    /**
     * 素材来源
     */
    private MaterialEnum.Source source;

    /**
     * 素材业务类型
     */
    private MaterialEnum.BizType bizType;

    /**
     * 是否仅查询普通素材
     */
    private CommonEnum.YesOrNo isNormal;

    /**
     * 素材业务号列表
     */
    private List<String> materialNoList;

    /**
     * 素材地址集合
     */
    private List<String> urls;

    /**
     * 来源业务号集合
     */
    private List<String> sourceBizNos;

    /**
     * 审核状态列表
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 设置单个素材业务号筛选
     *
     * @param materialNo 素材业务号
     */
    public void setMaterialNo(String materialNo) {
        this.materialNoList = doWrapperList(this.materialNoList, materialNo);
    }

    /**
     * 校验分页边界
     *
     * @return 是否满足分页边界
     */
    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
