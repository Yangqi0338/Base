package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.newzkl.platform.base.common.core.mybatis.handler.JsonStringListTypeHandler;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;
import org.dromara.mpe.autotable.annotation.UniqueIndex;

import java.time.LocalDateTime;
import java.util.List;

/**
* spu
* @author fang
*/
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class SpuDO extends BaseDO {
	/**
	 * 名称
	 * @ext 查询
	 */
    @Index
	private String name;
	/**
	 * 标题
	 * @ext 查询
	 */
	private String title;
	/**
	 * 搜索关键字
	 *
	 * @ext 逗号隔开
	 */
	private String searchKey;
	/**
	 * 图片
	 */
	private String img;
	/**
	 * 轮播图
	 */
	@TableField(typeHandler = JsonStringListTypeHandler.class)
	@ColumnType(value = MysqlTypeConstant.TEXT)
	private List<String> scrollImg;
	/**
	 * 视频
	 */
	@TableField(typeHandler = JsonStringListTypeHandler.class)
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private List<String> video;
	/**
	 * 图片素材
	 */
	@TableField(typeHandler = JsonStringListTypeHandler.class)
	@ColumnType(value = MysqlTypeConstant.TEXT)
	private List<String> image;
	/**
	 * 详情
	 */
	@TableField(typeHandler = JsonStringListTypeHandler.class)
	@ColumnType(value = MysqlTypeConstant.TEXT)
	private List<String> detail;
	/**
	 * 账号ID
	 */
    @Index
	private Long accountId;
	/**
	 * 所属平台分类
	 */
    @Index
	private Long categoryId;
	/**
	 * 品牌id
	 */
    @Index
	private Long brandId;
	/**
	 * 运费模板id
	 */
    @Index
	private Long freightTemplateId;
	/**
	 * 发货时效类型
	 */
    private SpuEnum.DeliverTimeType deliverTimeType;
	/**
	 * 最大发货天数
	 */
	private Integer maxDeliverDay;
	/**
     * 状态
	 */
    @Index
    private SpuEnum.State state;
	/**
	 * 编码
	 */
	@UniqueIndex(name = "uk_spu_code")
	private String code;
	/**
	 * 市场价
	 */
	private Money marketPrice;
	/**
	 * 供货价
	 */
	private Money supplyPrice;
	/**
     * 销售价
     */
    private Money salePrice;
    /**
     * 销售价
     */
    private Money unitPrice;
	/**
	 * 渠道类型
	 */
    private SpuEnum.ChannelType channelType;
	/**
	 * 外部供应链商品ID
	 */
	private String outSpuId;
	/**
	 * 角色ID
	 */
//    @OldColumnName("role_id")
    private AccountEnum.Identity identity;
	/**
	 * 真实销量
	 * @ext 由支付成功事件增量累加、只增不减、退款不回减
	 */
	private Integer sellNum;
	/**
	 * 审批状态
	 */
    private AuditEnum.State auditState;
	/**
	 * 审核通过时间
	 *
	 * <p>仅 {@code spuAuditSuccess} 真正审核通过时写入; 外部商品编辑直接置 SUCCESS 不写本列。
	 * 供应商账期为 GOODS_AUDIT (按商品审核通过时间每 N 日结算) 时, 本列是该 SPU 账单周期的起点。</p>
	 */
    private LocalDateTime auditPassTime;
	/**
	 * 首次上架时间
	 * @ext 仅首次进入在售状态时写入, 下架重上、修改商品或重新审核不重置
	 */
	private LocalDateTime firstListTime;
	/**
	 * 最后拒绝原因
	 * @ext 状态变更至待用户提交前的最后一次拒绝原因
	 */
	private String lastRefuseReason;
	/**
	 * 外部商品状态
	 * @ext 0 已上架，1 已下架
	 */
	private Integer outState;

    /**
     * 扩展字段
     * @ext JSON 列, 对象直传, 存分类/品牌/账号名称与价格区间
     */
    @JsonSerializable
    private SpuExpandVO expand;

	/**
	 * 销售属性
	 * @ext JSON 列, 对象直传, 格式 [{"name":"颜色","value":"[\"黑色\",\"白色\"]"}]; value 字段存原样字符串, getSpuAttributeDiff 依赖 JSON.parseArray 解析
	 */
	@JsonSerializable
	private List<SpuAttributeVO> saleAttribute;

	/**
	 * 参数属性
	 * @ext JSON 列, 对象直传, 格式同上
	 */
	@JsonSerializable
	private List<SpuAttributeVO> paramAttribute;
}
