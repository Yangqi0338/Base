package com.newzkl.platform.base.common.core.utils.generator;

import cn.hutool.core.util.HashUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;

import java.nio.charset.StandardCharsets;

/**
 * 身份混入编码生成器
 *
 * <p>格式: 日期 + 时间 + 4位序列 + 4位混入码。
 * 混入码 = base36(murmur32(creatorId|clientCode|salt)) 取低 4 位,
 * 观感与随机尾巴无异, 不可肉眼反推身份; 全局唯一仍由时间戳 + 序列保证,
 * 混入码仅用于区分创建人 + 端, 撞码无害</p>
 *
 * <p>归属校验走 {@link #verify} 重算比对, 单向散列不可逆, 无需从码提取身份</p>
 *
 * @author KC
 */
public class IdentityMixGenerator extends DateTimeGenerator {

    /**
     * 混入码位数(base36)
     */
    public static final int MIX_LENGTH = 4;

    /**
     * 混入码取值空间: 36^4
     */
    private static final long MIX_SPACE = (long) Math.pow(36, MIX_LENGTH);

    private static final String DEFAULT_SALT = "newzkl";

    private static String SALT = DEFAULT_SALT;

    /**
     * 配置混入盐值, 由启动方从配置注入; 未注入时用内置默认值
     */
    public static void setSalt(String salt) {
        if (StrUtil.isNotBlank(salt)) {
            SALT = salt;
        }
    }

    /**
     * 身份参数
     *
     * @param creatorId  创建人 id
     * @param clientCode 客户端 code, 见 AccountEnum.Client
     */
    public record MixIdentity(Long creatorId, String clientCode) {
    }

    /**
     * 生成带身份混入码的编码
     *
     * @param entity {@link MixIdentity} 或 Object[]{creatorId, clientCode}
     */
    @Override
    public String nextUUID(Object entity) {
        return super.nextUUID(null) + mixCode(entity);
    }

    /**
     * 校验编码归属: 重算混入码与编码尾巴比对
     *
     * <p>旧码(无混入尾巴, 如 SS 前缀存量数据)不适用本校验, 调用方按前缀自行放行</p>
     *
     * @param code       完整业务编码(含业务前缀)
     * @param creatorId  创建人 id
     * @param clientCode 客户端 code
     * @return 尾巴与重算结果一致为 true
     */
    public static boolean verify(String code, Long creatorId, String clientCode) {
        return StrUtil.isNotBlank(code)
                && code.endsWith(mixCode(new MixIdentity(creatorId, clientCode)));
    }

    private static String mixCode(Object entity) {
        MixIdentity identity = parseIdentity(entity);
        String source = identity.creatorId() + "|" + identity.clientCode() + "|" + SALT;
        long hash = Integer.toUnsignedLong(HashUtil.murmur32(source.getBytes(StandardCharsets.UTF_8)));
        return StrUtil.padPre(Long.toString(hash % MIX_SPACE, 36), MIX_LENGTH, '0');
    }

    private static MixIdentity parseIdentity(Object entity) {
        if (entity instanceof MixIdentity identity) {
            return identity;
        }
        if (entity instanceof Object[] args && args.length >= 2) {
            return new MixIdentity(
                    NumberUtil.parseLong(StrUtil.toStringOrNull(args[0])),
                    StrUtil.toStringOrNull(args[1]));
        }
        throw new PlatformException(BaseErrorCode.CUSTOM, "!!IdentityMixGenerator 需要创建人id与客户端code!!");
    }
}
