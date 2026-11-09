package com.newzkl.platform.base.biz.course.model.course.vo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 课程扩展字段
 *
 * <p>承载由分类/讲师聚合而来的回显快照, 写时定格, 改名不回溯, 与 SpuExpandVO 模式一致</p>
 *
 * @author KC
 */
@Data
@TableName(autoResultMap = true)
public class CourseExpandVO implements Serializable {

    /**
     * 讲师名称
     *
     * @ext 发布人名称快照, 校验发布人时服务端回填, 发布人删除后仍回显
     */
    private String lecturerName;

    /**
     * 分类名称集合
     *
     * @ext 课程侧/学习侧统一使用多分类列表存储, 单分类时列表大小为1
     */
    private List<String> categoryNames;
}
