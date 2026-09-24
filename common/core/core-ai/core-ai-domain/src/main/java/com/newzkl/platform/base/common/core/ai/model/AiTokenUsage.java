package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 调用的 token 用量
 *
 * @param promptTokens     输入 token 数
 * @param completionTokens 输出 token 数
 * @param totalTokens      总 token 数
 * @author KC
 */
public record AiTokenUsage(
        Long promptTokens,
        Long completionTokens,
        Long totalTokens
) {

    /**
     * 叠加两次调用的用量（单轮内的多次 LLM 调用按调用次数累加）
     *
     * @param left  已累计用量，可为空
     * @param right 本次用量，可为空
     * @return 叠加后的用量，两侧皆空返回 null
     */
    public static AiTokenUsage sum(AiTokenUsage left, AiTokenUsage right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return new AiTokenUsage(add(left.promptTokens(), right.promptTokens()),
                add(left.completionTokens(), right.completionTokens()),
                add(left.totalTokens(), right.totalTokens()));
    }

    /**
     * 单个指标相加（两侧皆空时保持为空，不臆造 0）
     */
    private static Long add(Long left, Long right) {
        if (left == null && right == null) {
            return null;
        }
        return (left != null ? left : 0L) + (right != null ? right : 0L);
    }
}