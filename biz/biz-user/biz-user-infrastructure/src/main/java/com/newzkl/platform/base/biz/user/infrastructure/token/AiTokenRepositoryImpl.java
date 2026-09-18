package com.newzkl.platform.base.biz.user.infrastructure.token;

import com.newzkl.platform.base.biz.user.domain.token.repository.AiTokenRepository;
import com.newzkl.platform.base.biz.user.infrastructure.token.dao.AiTokenAccountDAO;
import com.newzkl.platform.base.biz.user.infrastructure.token.dao.AiTokenLogDAO;
import com.newzkl.platform.base.biz.user.infrastructure.token.entity.AiTokenAccountDO;
import com.newzkl.platform.base.biz.user.infrastructure.token.entity.AiTokenLogDO;
import com.newzkl.platform.base.biz.user.model.token.AiTokenAccountVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * AI Token Repository 实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class AiTokenRepositoryImpl implements AiTokenRepository {

    private final AiTokenAccountDAO tokenAccountDAO;
    private final AiTokenLogDAO tokenLogDAO;

    @Override
    public Optional<AiTokenAccountVO> findByAccountId(Long accountId) {
        AiTokenAccountDO do_ = tokenAccountDAO.selectOne(
                new LambdaQueryWrapper<AiTokenAccountDO>().eq(AiTokenAccountDO::getAccountId, accountId));
        return Optional.ofNullable(do_).map(this::toVO);
    }

    @Override
    public void addAmount(Long accountId, Long amount) {
        AiTokenAccountDO do_ = tokenAccountDAO.selectOne(
                new LambdaQueryWrapper<AiTokenAccountDO>().eq(AiTokenAccountDO::getAccountId, accountId));
        if (do_ == null) {
            do_ = new AiTokenAccountDO();
            do_.setAccountId(accountId);
            do_.setRemainingToken(amount);
            do_.setTotalPurchased(amount);
            do_.setTotalConsumed(0L);
            tokenAccountDAO.insert(do_);
        } else {
            do_.setRemainingToken(do_.getRemainingToken() + amount);
            do_.setTotalPurchased(do_.getTotalPurchased() + amount);
            do_.setUpdateTime(LocalDateTime.now());
            tokenAccountDAO.updateById(do_);
        }
    }

    @Override
    public void subAmount(Long accountId, Long amount) {
        AiTokenAccountDO do_ = tokenAccountDAO.selectOne(
                new LambdaQueryWrapper<AiTokenAccountDO>().eq(AiTokenAccountDO::getAccountId, accountId));
        if (do_ != null) {
            do_.setRemainingToken(do_.getRemainingToken() - amount);
            do_.setTotalConsumed(do_.getTotalConsumed() + amount);
            do_.setUpdateTime(LocalDateTime.now());
            tokenAccountDAO.updateById(do_);
        }
    }

    @Override
    public void insertLog(Long accountId, Long amount, String action, String remark) {
        AiTokenLogDO logDO = new AiTokenLogDO();
        logDO.setAccountId(accountId);
        logDO.setAmount(amount);
        logDO.setAction(action);
        logDO.setRemark(remark);
        tokenLogDAO.insert(logDO);
    }

    private AiTokenAccountVO toVO(AiTokenAccountDO do_) {
        return new AiTokenAccountVO(
                do_.getId(),
                do_.getAccountId(),
                do_.getIdentity(),
                do_.getRemainingToken(),
                do_.getTotalPurchased(),
                do_.getTotalConsumed(),
                do_.getUpdateTime()
        );
    }
}
