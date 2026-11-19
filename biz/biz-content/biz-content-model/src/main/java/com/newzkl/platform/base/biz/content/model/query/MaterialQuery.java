package com.newzkl.platform.base.biz.content.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 素材查询条件
 *
 * @author Reach
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQuery extends BizPageQuery {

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
    public void setMaterialNo(String materialNo) {
        this.materialNoList = doWrapperList(this.materialNoList, materialNo);
    }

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
     * 校验分页边界
     *
     * @return 是否满足分页边界
     */
    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }

    @AllArgsConstructor
    @Getter
    public enum SortType implements SortField {
        /** 默认, 主键倒序 */
        DEFAULT(-1, "id", "DESC"),
        ;
        private final Integer code;
        private final String field;
        private final String mode;
    }
}
