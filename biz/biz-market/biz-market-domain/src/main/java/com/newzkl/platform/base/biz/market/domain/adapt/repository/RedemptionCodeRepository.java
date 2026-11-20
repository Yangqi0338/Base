package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 兑换码券码仓储
 */
public interface RedemptionCodeRepository {

    /**
     * 批量新增券码
     *
     * @param codes 券码数据
     */
    void createCodes(List<RedemptionCodeDTO> codes);

    /**
     * 查询已存在的券码
     *
     * @param codes 券码集合
     * @return 已存在券码集合, 无数据返回空集合
     */
    Set<String> listExistingCodes(List<String> codes);

    /**
     * 按主键查询
     *
     * @param id 券码行ID
     * @return 券码数据, 不存在返回 null
     */
    RedemptionCodeDTO detail(Long id);

    /**
     * 按券码查询
     *
     * @param code 券码
     * @return 券码数据, 不存在返回 null
     */
    RedemptionCodeDTO detailByCode(String code);

    /**
     * 分页查询
     *
     * @param req 查询入参
     * @return 券码分页
     */
    Page<RedemptionCodeDTO> page(RedemptionCodeQuery req);

    /**
     * 列表查询
     *
     * @param req 查询入参
     * @return 券码列表, 无数据返回空集合
     */
    List<RedemptionCodeDTO> list(RedemptionCodeQuery req);

    /**
     * 按批次批量统计指定状态的券码数量
     *
     * @param batchIds 批次ID集合
     * @param state    券码状态
     * @return 批次ID到数量的映射, 无数据返回空 Map
     */
    Map<Long, Long> countByBatchIdsAndState(List<Long> batchIds, RedemptionCodeEnum.CodeState state);

    /**
     * 统计批次下指定状态的券码数量
     *
     * @param batchId 批次ID
     * @param state   券码状态
     * @return 数量
     */
    long countByBatchAndState(Long batchId, RedemptionCodeEnum.CodeState state);

    /**
     * 统计批次下指定账号已使用的券码数量
     *
     * @param batchId   批次ID
     * @param accountId 账号ID
     * @return 数量
     */
    long countUsedByBatchAndAccount(Long batchId, Long accountId);

    /**
     * 把未使用券码置为已使用并写入核销信息
     *
     * @param id        券码行ID
     * @param accountId 使用账号ID
     * @param phone     使用手机号
     * @param usedTime  使用时间
     * @return 更新行数, 0 表示状态已被其他请求改变
     */
    int use(Long id, Long accountId, String phone, LocalDateTime usedTime);

    /**
     * 把批次下未使用券码批量置为目标状态
     *
     * @param batchId 批次ID
     * @param target  目标状态
     * @return 更新行数
     */
    int updateStateByBatch(Long batchId, RedemptionCodeEnum.CodeState target);
}
