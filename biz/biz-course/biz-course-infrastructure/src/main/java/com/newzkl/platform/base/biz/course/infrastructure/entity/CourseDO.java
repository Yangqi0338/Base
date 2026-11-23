package com.newzkl.platform.base.biz.course.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.common.core.mybatis.handler.NumberCommaListTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 课程数据对象
 *
 * <p>价格列单位为分, 入参单位为元, 换算在仓储实现完成。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_course_no", type = IndexTypeEnum.UNIQUE, fields = {"courseNo", "delFlag"}),
})
public class CourseDO extends BaseDO {

    /**
     * 课程编码
     */
    @BusinessCode(BusinessType.COURSE)
    private String courseNo;

    /**
     * 课程标题
     */
    private String title;

    /**
     * 课程简介
     */
    @ColumnType(length = 2000)
    private String intro;

    /**
     * 讲师ID
     * @ext 关联讲师表主键
     */
    private Long lecturerId;

    /**
     * 课程分类ID串
     * @ext 逗号分隔多个分类ID, 关联课程分类表主键
     */
    @TableField(value = "category_id", typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> categoryId;

    /**
     * 身份
     * @ext 1002 渠道商课程, 1 平台学习内容, 两类数据共用本表以此区分(AccountEnum.Identity)
     */
    private AccountEnum.Identity identity;

    /**
     * 可见渠道
     * @ext 逗号分隔, 枚举 SUPPLIER/CHANNEL/CONSUMER, 仅平台学习内容使用
     */
    private String channels;

    /**
     * 发布时间
     * @ext 空则创建时回填当前时间, 仅平台学习内容使用
     */
    private LocalDateTime publishTime;

    /**
     * 综合排序权重
     * @ext 0-999, 越大越靠前, 仅平台学习内容使用
     */
    private Integer sortValue;

    /**
     * 热度指数
     *
     * <p>运营展示指数, 不代表真实浏览量或学习人数, 仅平台学习内容使用</p>
     *
     * @ext 0 为未初始化哨兵, 存量课程保持 0 不参与自增, 空值累加时按 0 兜底; 上架时随机初始化 120~400,
     * 前 7 天每日自增 50~200, 第 8~30 天每日自增 10~100, 满 30 天永久停止
     */
    private Long hotValue;

    /**
     * 原价
     */
    private Money originalPrice;

    /**
     * 售价
     */
    private Money sellPrice;

    /**
     * 虚拟购买次数
     */
    private Integer virtualPurchaseCount;

    /**
     * 实际购买数量
     */
    private Integer purchaseCount;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 轮播图URL
     * @ext 多个用逗号分隔
     */
    private String carouselImages;

    /**
     * 视频介绍URL
     */
    private String videoUrl;

    /**
     * 课程详情富文本
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String details;

    /**
     * 章节总数
     * @ext 冗余字段
     */
    private Integer chapterCount;

    /**
     * 课程总时长
     * @ext 单位百分秒, 冗余字段
     */
    private Long totalDurationCentisecond;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 扩展信息
     */
    @JsonSerializable
    private CourseExpandVO expand;
}
