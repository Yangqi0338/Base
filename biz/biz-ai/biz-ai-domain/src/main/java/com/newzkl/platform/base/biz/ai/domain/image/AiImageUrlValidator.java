package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * 图片设计参考图地址校验
 *
 * <p>只接受公网 http/https 绝对地址; 拒绝 localhost、环回、私有、链路本地、保留、组播与云元数据地址,
 * 域名解析出的所有 IP 均须为公网地址; 元信息查询侧关闭自动跳转, 3xx 视为不可用</p>
 */
public final class AiImageUrlValidator {

    /**
     * 校验失败提示
     */
    private static final String MESSAGE_INVALID = "参考图必须是公网 http/https 地址";

    private AiImageUrlValidator() {
    }

    /**
     * 校验参考图地址
     *
     * @param imageUrl 图片地址
     */
    public static void validate(String imageUrl) {
        URI uri = parse(imageUrl);
        String scheme = uri.getScheme();
        ThrowsException.isTrue(scheme == null
                        || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)),
                BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        ThrowsException.isTrue(uri.getUserInfo() != null, BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        String host = uri.getHost();
        ThrowsException.isTrue(host == null || host.isBlank(), BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        String normalizedHost = host.replace("[", "").replace("]", "");
        ThrowsException.isTrue(isLocalhostName(normalizedHost), BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(normalizedHost);
        } catch (UnknownHostException e) {
            ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "参考图地址无法解析");
            return;
        }
        ThrowsException.isTrue(addresses.length == 0, BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        for (InetAddress address : addresses) {
            ThrowsException.isTrue(!isPublic(address), BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
        }
    }

    private static URI parse(String imageUrl) {
        try {
            return URI.create(imageUrl);
        } catch (Exception e) {
            ThrowsException.exception(BaseErrorCode.PARAM.getCode(), MESSAGE_INVALID);
            return URI.create("http://invalid");
        }
    }

    private static boolean isLocalhostName(String host) {
        String lower = host.toLowerCase();
        return "localhost".equals(lower) || lower.endsWith(".localhost")
                || "localhost.localdomain".equals(lower);
    }

    private static boolean isPublic(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            if (first == 0 || first == 10 || first == 127 || first >= 224) {
                return false;
            }
            if (first == 169 && second == 254) {
                return false;
            }
            if (first == 172 && second >= 16 && second <= 31) {
                return false;
            }
            if (first == 192 && second == 168) {
                return false;
            }
            if (first == 100 && second >= 64 && second <= 127) {
                return false;
            }
            return !(first == 198 && (second == 18 || second == 19));
        }
        if (bytes.length == 16) {
            int first = bytes[0] & 0xFF;
            if ((first & 0xFE) == 0xFC) {
                return false;
            }
            if (first == 0xFE && (bytes[1] & 0xC0) == 0x80) {
                return false;
            }
            return true;
        }
        return false;
    }
}
