package com.example.common;

import lombok.extern.slf4j.Slf4j;

/**
 * 通用工具类
 */
@Slf4j
public class CommonUtils {

    /**
     * 校验字符串是否为空
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * 校验字符串是否非空
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    /**
     * 格式化日志信息
     */
    public static String formatLog(String message, Object... args) {
        if (args != null && args.length > 0) {
            return String.format(message, args);
        }
        return message;
    }
}
