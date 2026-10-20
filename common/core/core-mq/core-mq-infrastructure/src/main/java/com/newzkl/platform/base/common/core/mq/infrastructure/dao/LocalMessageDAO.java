package com.newzkl.platform.base.common.core.mq.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mq.infrastructure.entity.LocalMessageDO;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;

import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本地消息 DAO
 *
 * <p>原 {@code getLwById} 与 {@code getLwByOutKey} 已并入 {@link #getLw(LocalMessageDTO)}:
 * 主键取 {@code BaseDTO.id}, 外部唯一键沿用 DTO 既有 {@code outKey} 字段;
 * 字段为空时不追加对应条件。</p>
 *
 * @author fang
 */
@Mapper
public interface LocalMessageDAO extends BaseMapper<LocalMessageDO> {

    /**
     * 构建本地消息查询条件
     *
     * <p>覆盖发送状态、可消费标识、外部唯一键、主题、标签模糊与发送时间上限;
     * 另按主键等值定位(原 {@code getLwById})。</p>
     *
     * @param dto 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<LocalMessageDO> getLw(LocalMessageDTO dto) {
        BaseLambdaQueryWrapper<LocalMessageDO> lw = new BaseLambdaQueryWrapper<>();
        lw.notNullEq(LocalMessageDO::getId, dto.getId())
                .notEmptyEq(LocalMessageDO::getSendState, dto.getSendState())
                .notEmptyEq(LocalMessageDO::getCanConsume, dto.getCanConsume())
                .notEmptyEq(LocalMessageDO::getOutKey, dto.getOutKey())
                .notEmptyEq(LocalMessageDO::getTopic, dto.getTopic())
                .notEmptyLike(LocalMessageDO::getTag, dto.getTag())
                .notEmptyLt(LocalMessageDO::getSendTime, dto.getSendTime());
        return lw;
    }
}
