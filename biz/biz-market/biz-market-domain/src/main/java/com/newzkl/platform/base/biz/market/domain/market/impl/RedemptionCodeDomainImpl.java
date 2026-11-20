package com.newzkl.platform.base.biz.market.domain.market.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PrivilegeLevelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeBatchRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeRepository;
import com.newzkl.platform.base.biz.market.domain.market.RedemptionCodeDomain;
import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.domain.market.support.RedemptionCodeGenerator;
import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeBatchDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeRedeemDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeBatchCreateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeBatchRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeExportRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 兑换码领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedemptionCodeDomainImpl implements RedemptionCodeDomain {

    /**
     * 单次批量插入券码条数
     */
    private static final int CODE_INSERT_CHUNK_SIZE = 500;

    /**
     * 券码冲突重新生成的最大轮次
     */
    private static final int CODE_CONFLICT_RETRY = 3;

    private final RedemptionCodeBatchRepository batchRepository;

    private final RedemptionCodeRepository codeRepository;

    private final VirtualPackageDomain virtualPackageDomain;

    private final PrivilegeLevelApi privilegeLevelApi;

    private final RedemptionCodeGenerator codeGenerator;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(RedemptionCodeBatchCreateReq req) {
        ThrowsException.isTrue(req.getRelationType() != RedemptionCodeEnum.RelationType.ENTERPRISE_SERVICE,
                RedemptionCodeErrorCode.RELATION_TYPE_UNSUPPORTED);
        VirtualPackageDTO packageDTO = virtualPackageDomain.get(req.getRelationId());
        ThrowsException.isTrue(PackageEnum.Type.SERVICE != packageDTO.getPackageType(),
                RedemptionCodeErrorCode.RELATION_PACKAGE_INVALID);
        List<AccountEnum.Identity> applicableIdentities = distinct(req.getApplicableIdentities());
        ThrowsException.isTrue(applicableIdentities.isEmpty()
                        || packageDTO.getSaleScope() == null
                        || !packageDTO.getSaleScope().containsAll(applicableIdentities),
                RedemptionCodeErrorCode.APPLICABLE_SCOPE_INVALID);
        ThrowsException.isFalse(req.getStartTime().isBefore(req.getEndTime()),
                RedemptionCodeErrorCode.VALIDITY_TIME_INVALID);

        RedemptionCodeBatchDTO batch = TransferUtils.transfer(req, RedemptionCodeBatchDTO::new);
        batch.setApplicableIdentities(applicableIdentities);
        batch.setState(RedemptionCodeEnum.BatchState.ACTIVE);
        Long batchId = batchRepository.create(batch);
        createCodes(batchId, req.getQuantity());
        log.info("[market][redemption] 批次创建完成 batchId={} quantity={} packageId={}",
                batchId, req.getQuantity(), req.getRelationId());
    }

    @Override
    public Page<RedemptionCodeBatchRes> page(RedemptionCodeBatchQuery req) {
        Page<RedemptionCodeBatchDTO> page = batchRepository.page(req);
        Page<RedemptionCodeBatchRes> result = TransferUtils.transferPage(page, RedemptionCodeBatchRes::new);
        fillCounts(result.getRecords());
        return result;
    }

    @Override
    public RedemptionCodeBatchRes detail(Long id) {
        RedemptionCodeBatchRes res = TransferUtils.transfer(getBatch(id), RedemptionCodeBatchRes::new);
        fillCounts(List.of(res));
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void end(Long id) {
        close(getBatch(id), RedemptionCodeEnum.BatchState.ENDED, RedemptionCodeEnum.CodeState.EXPIRED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        close(getBatch(id), RedemptionCodeEnum.BatchState.CANCELLED, RedemptionCodeEnum.CodeState.CANCELLED);
    }

    @Override
    public Page<RedemptionCodeRes> pageCodes(RedemptionCodeQuery req) {
        if (StrUtil.isNotBlank(req.getCode())) {
            req.setCode(normalize(req.getCode()));
        }
        return TransferUtils.transferPage(codeRepository.page(req), RedemptionCodeRes::new);
    }

    @Override
    public List<RedemptionCodeExportRes> export(Long batchId, RedemptionCodeEnum.CodeState state) {
        RedemptionCodeBatchDTO batch = getBatch(batchId);
        VirtualPackageDTO packageDTO = virtualPackageDomain.get(batch.getRelationId());
        RedemptionCodeQuery query = new RedemptionCodeQuery();
        query.setBatchId(batchId);
        query.setState(state == null ? RedemptionCodeEnum.CodeState.UNUSED : state);
        return codeRepository.list(query).stream()
                .map(code -> toExportRes(code, batch, packageDTO))
                .toList();
    }

    @Override
    public RedemptionCodeRedeemDTO redeem(String code, Long accountId, String phone,
                                          AccountEnum.Identity identity) {
        RedemptionCodeDTO codeDTO = codeRepository.detailByCode(normalize(code));
        ThrowsException.isTrue(codeDTO == null, RedemptionCodeErrorCode.CODE_NOT_FOUND);
        RedemptionCodeBatchDTO batch = getBatch(codeDTO.getBatchId());

        if (RedemptionCodeEnum.CodeState.USED == codeDTO.getState()) {
            ThrowsException.isTrue(!Objects.equals(accountId, codeDTO.getUsedAccountId()),
                    RedemptionCodeErrorCode.CODE_USED);
            VirtualPackageDTO usedPackage = virtualPackageDomain.get(batch.getRelationId());
            return buildRedeemDTO(codeDTO, batch, usedPackage, false);
        }
        ThrowsException.isTrue(RedemptionCodeEnum.CodeState.EXPIRED == codeDTO.getState(),
                RedemptionCodeErrorCode.CODE_EXPIRED);
        ThrowsException.isTrue(RedemptionCodeEnum.CodeState.CANCELLED == codeDTO.getState(),
                RedemptionCodeErrorCode.CODE_CANCELLED);

        ThrowsException.isTrue(RedemptionCodeEnum.BatchState.ACTIVE != batch.getState(),
                RedemptionCodeErrorCode.BATCH_NOT_ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        ThrowsException.isTrue(now.isBefore(batch.getStartTime()) || now.isAfter(batch.getEndTime()),
                RedemptionCodeErrorCode.BATCH_NOT_ACTIVE);
        ThrowsException.isTrue(identity == null
                        || batch.getApplicableIdentities() == null
                        || !batch.getApplicableIdentities().contains(identity),
                RedemptionCodeErrorCode.IDENTITY_NOT_APPLICABLE);
        VirtualPackageDTO packageDTO = loadRedeemablePackage(batch, identity);

        if (batch.getPerAccountLimit() != null) {
            long usedCount = codeRepository.countUsedByBatchAndAccount(batch.getId(), accountId);
            ThrowsException.isTrue(usedCount >= batch.getPerAccountLimit(),
                    RedemptionCodeErrorCode.ACCOUNT_LIMIT_EXCEEDED);
        }

        int updated = codeRepository.use(codeDTO.getId(), accountId, phone, now);
        if (updated == 0) {
            return resolveUseConflict(codeDTO.getId(), accountId, batch, packageDTO);
        }

        RedemptionCodeRedeemDTO result = buildRedeemDTO(codeDTO, batch, packageDTO, true);
        result.setAccountId(accountId);
        result.setClient(identity.getClient());
        result.setValidityHours(packageDTO.getBaseValidityHours());
        log.info("[market][redemption] 券码状态核销完成 batchId={} accountId={} packageId={}",
                batch.getId(), accountId, packageDTO.getId());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expire() {
        List<RedemptionCodeBatchDTO> batches = batchRepository.listActiveEndedBefore(LocalDateTime.now());
        batches.forEach(batch ->
                close(batch, RedemptionCodeEnum.BatchState.ENDED, RedemptionCodeEnum.CodeState.EXPIRED));
        return batches.size();
    }

    /**
     * 加载可核销套餐
     *
     * @param batch    批次
     * @param identity 当前身份
     * @return 套餐数据
     */
    private VirtualPackageDTO loadRedeemablePackage(RedemptionCodeBatchDTO batch, AccountEnum.Identity identity) {
        VirtualPackageDTO packageDTO = virtualPackageDomain.get(batch.getRelationId());
        ThrowsException.isTrue(PackageEnum.Type.SERVICE != packageDTO.getPackageType(),
                RedemptionCodeErrorCode.RELATION_PACKAGE_INVALID);
        ThrowsException.isTrue(CommonEnum.YesOrNo.YES != packageDTO.getState(),
                PackageErrorCode.PACKAGE_NOT_SALE);
        ThrowsException.isTrue(packageDTO.getSaleScope() == null
                        || !packageDTO.getSaleScope().contains(identity),
                PackageErrorCode.PACKAGE_NOT_SALE);
        return packageDTO;
    }

    /**
     * 处理状态 CAS 失败
     *
     * @param codeId    券码行ID
     * @param accountId 当前账号ID
     * @param batch     批次
     * @param packageDTO 套餐
     * @return 同账号重复提交时返回成功
     */
    private RedemptionCodeRedeemDTO resolveUseConflict(Long codeId, Long accountId, RedemptionCodeBatchDTO batch,
                                                       VirtualPackageDTO packageDTO) {
        RedemptionCodeDTO latest = codeRepository.detail(codeId);
        ThrowsException.isTrue(latest == null, RedemptionCodeErrorCode.CODE_NOT_FOUND);
        if (RedemptionCodeEnum.CodeState.USED == latest.getState()
                && Objects.equals(accountId, latest.getUsedAccountId())) {
            return buildRedeemDTO(latest, batch, packageDTO, false);
        }
        if (RedemptionCodeEnum.CodeState.EXPIRED == latest.getState()) {
            return ThrowsException.exception(RedemptionCodeErrorCode.CODE_EXPIRED);
        }
        if (RedemptionCodeEnum.CodeState.CANCELLED == latest.getState()) {
            return ThrowsException.exception(RedemptionCodeErrorCode.CODE_CANCELLED);
        }
        return ThrowsException.exception(RedemptionCodeErrorCode.CODE_USED);
    }

    /**
     * 关闭批次并把未使用券码置为目标状态
     *
     * @param batch      批次
     * @param target     批次目标状态
     * @param codeTarget 券码目标状态
     */
    private void close(RedemptionCodeBatchDTO batch, RedemptionCodeEnum.BatchState target,
                       RedemptionCodeEnum.CodeState codeTarget) {
        if (target == batch.getState()) {
            return;
        }
        ThrowsException.isTrue(RedemptionCodeEnum.BatchState.ACTIVE != batch.getState(),
                RedemptionCodeErrorCode.BATCH_STATE_INVALID);
        int updated = batchRepository.updateState(batch.getId(),
                RedemptionCodeEnum.BatchState.ACTIVE, target);
        if (updated == 0) {
            RedemptionCodeBatchDTO latest = getBatch(batch.getId());
            if (target == latest.getState()) {
                return;
            }
            ThrowsException.exception(RedemptionCodeErrorCode.BATCH_STATE_INVALID);
        }
        codeRepository.updateStateByBatch(batch.getId(), codeTarget);
        log.info("[market][redemption] 批次关闭完成 batchId={} state={}", batch.getId(), target);
    }

    /**
     * 生成指定数量的券码并按批插入
     *
     * @param batchId  批次ID
     * @param quantity 生成数量
     */
    private void createCodes(Long batchId, int quantity) {
        int remaining = quantity;
        while (remaining > 0) {
            int size = Math.min(remaining, CODE_INSERT_CHUNK_SIZE);
            insertChunk(generateChunk(batchId, size));
            remaining -= size;
        }
    }

    /**
     * 生成一块券码
     *
     * @param batchId 批次ID
     * @param size    数量
     * @return 券码数据
     */
    private List<RedemptionCodeDTO> generateChunk(Long batchId, int size) {
        Set<String> codes = new HashSet<>();
        while (codes.size() < size) {
            codes.add(codeGenerator.generate());
        }
        return codes.stream().map(value -> {
            RedemptionCodeDTO code = new RedemptionCodeDTO();
            code.setBatchId(batchId);
            code.setCode(value);
            code.setState(RedemptionCodeEnum.CodeState.UNUSED);
            return code;
        }).toList();
    }

    /**
     * 插入一块券码, 与已有券码冲突时重新生成
     *
     * @param chunk 券码数据
     */
    private void insertChunk(List<RedemptionCodeDTO> chunk) {
        for (int attempt = 0; attempt < CODE_CONFLICT_RETRY; attempt++) {
            Set<String> existing = codeRepository.listExistingCodes(
                    chunk.stream().map(RedemptionCodeDTO::getCode).toList());
            if (existing.isEmpty()) {
                codeRepository.createCodes(chunk);
                return;
            }
            refreshCodes(chunk, existing);
        }
        ThrowsException.platform(BaseErrorCode.SERVER);
    }

    /**
     * 重新生成冲突或重复的券码
     *
     * @param chunk    券码数据
     * @param existing 已存在券码
     */
    private void refreshCodes(List<RedemptionCodeDTO> chunk, Set<String> existing) {
        Set<String> used = new HashSet<>();
        for (RedemptionCodeDTO code : chunk) {
            String value = code.getCode();
            if (existing.contains(value) || !used.add(value)) {
                do {
                    value = codeGenerator.generate();
                } while (existing.contains(value) || used.contains(value));
                code.setCode(value);
                used.add(value);
            }
        }
    }

    /**
     * 填充批次统计数量
     *
     * @param records 批次出参
     */
    private void fillCounts(List<RedemptionCodeBatchRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> batchIds = records.stream().map(RedemptionCodeBatchRes::getId).toList();
        Map<Long, Long> used = codeRepository.countByBatchIdsAndState(
                batchIds, RedemptionCodeEnum.CodeState.USED);
        Map<Long, Long> expired = codeRepository.countByBatchIdsAndState(
                batchIds, RedemptionCodeEnum.CodeState.EXPIRED);
        records.forEach(record -> {
            record.setUsedCount(used.getOrDefault(record.getId(), 0L));
            record.setExpiredCount(expired.getOrDefault(record.getId(), 0L));
        });
    }

    /**
     * 组装导出数据
     *
     * @param code       券码
     * @param batch      批次
     * @param packageDTO 套餐
     * @return 导出数据
     */
    private RedemptionCodeExportRes toExportRes(RedemptionCodeDTO code, RedemptionCodeBatchDTO batch,
                                                VirtualPackageDTO packageDTO) {
        RedemptionCodeExportRes res = new RedemptionCodeExportRes();
        res.setCode(code.getCode());
        res.setBatchId(batch.getId());
        res.setActivityName(batch.getActivityName());
        res.setPackageId(packageDTO.getId());
        res.setPackageName(packageDTO.getPackageName());
        res.setStartTime(batch.getStartTime());
        res.setEndTime(batch.getEndTime());
        res.setState(code.getState());
        return res;
    }

    /**
     * 组装核销结果
     *
     * @param code       券码
     * @param batch      批次
     * @param packageDTO 套餐
     * @param activate   是否需要激活权益
     * @return 核销结果
     */
    private RedemptionCodeRedeemDTO buildRedeemDTO(RedemptionCodeDTO code, RedemptionCodeBatchDTO batch,
                                                   VirtualPackageDTO packageDTO, boolean activate) {
        RedemptionCodeRedeemDTO result = new RedemptionCodeRedeemDTO();
        result.setCode(code.getCode());
        result.setBatchId(batch.getId());
        result.setPackageId(packageDTO.getId());
        result.setPackageName(packageDTO.getPackageName());
        result.setLevelId(packageDTO.getLevelId());
        result.setLevelName(levelName(packageDTO.getLevelId()));
        result.setActivate(activate);
        return result;
    }

    /**
     * 取等级名称
     *
     * @param levelId 等级ID
     * @return 等级名称, 未配置等级时返回 null
     */
    private String levelName(Long levelId) {
        if (levelId == null) {
            return null;
        }
        PrivilegeLevelDTO level = privilegeLevelApi.level(levelId);
        return level == null ? null : level.getName();
    }

    /**
     * 按主键取批次, 不存在时抛业务异常
     *
     * @param id 批次ID
     * @return 批次数据
     */
    private RedemptionCodeBatchDTO getBatch(Long id) {
        RedemptionCodeBatchDTO batch = batchRepository.detail(id);
        ThrowsException.isTrue(batch == null, RedemptionCodeErrorCode.BATCH_NOT_FOUND);
        return batch;
    }

    /**
     * 去重适用对象
     *
     * @param identities 适用对象集合
     * @return 去重后的适用对象
     */
    private List<AccountEnum.Identity> distinct(List<AccountEnum.Identity> identities) {
        if (CollUtil.isEmpty(identities)) {
            return List.of();
        }
        return identities.stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * 券码输入归一化
     *
     * @param code 原始输入
     * @return 转大写并去除首尾空格的券码
     */
    private String normalize(String code) {
        return StrUtil.isBlank(code) ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
