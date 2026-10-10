package com.newzkl.platform.base.biz.content.model.material;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 素材上传结果
 *
 * <p>逐条返回: 校验通过并入库的素材与失败条目及原因</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialUploadRes {

    /**
     * 入库成功的素材
     */
    private List<MaterialRes> materials;

    /**
     * 入库失败的条目
     */
    private List<Failure> failures;

    /**
     * 单条上传失败明细
     *
     * @author Reach
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Failure {

        /**
         * 失败条目的素材地址
         */
        private String url;

        /**
         * 失败原因
         * @ext 校验不通过的直接原因, 供前端逐条提示
         */
        private String reason;
    }
}