package com.newzkl.platform.base.biz.content.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * 素材关联查询条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialRelationQuery extends BizPageQuery {

    /**
     * 素材业务类型
     */
    private MaterialEnum.BizType bizType;

    /**
     * 业务主键列表
     */
    private List<Long> bizIds;

    /**
     * 素材主键列表
     */
    private List<Long> materialIds;

    /**
     * 设置单个业务主键
     *
     * @param bizId 业务主键
     */
    public void setBizId(Long bizId) {
        this.bizIds = doWrapperList(this.bizIds, bizId);
    }

    /**
     * 设置单个素材主键
     *
     * @param materialId 素材主键
     */
    public void setMaterialId(Long materialId) {
        this.materialIds = doWrapperList(this.materialIds, materialId);
    }

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 排序项
         */
        DEFAULT(-1, "sort,id", "DESC"),
        ;

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段
         */
        private final String field;

        /**
         * 排序方向
         */
        private final String mode;
    }
}
