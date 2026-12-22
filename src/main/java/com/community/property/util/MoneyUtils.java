package com.community.property.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额工具：统一 BigDecimal、两位小数、四舍五入，并提供收据金额大写转换
 */
public final class MoneyUtils {

    public static final int SCALE = 2;

    private static final String[] DIGITS = {"零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖"};
    private static final String[] UNITS = {"", "拾", "佰", "仟"};
    private static final String[] SECTIONS = {"", "万", "亿", "万亿"};

    private MoneyUtils() {
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? zero() : value;
    }

    public static BigDecimal scale(BigDecimal value) {
        return nullToZero(value).setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static boolean eq(BigDecimal a, BigDecimal b) {
        return scale(a).compareTo(scale(b)) == 0;
    }

    /**
     * 人民币金额转大写，例如 161.10 → 壹佰陆拾壹元壹角整
     */
    public static String toChinese(BigDecimal amount) {
        BigDecimal value = scale(amount);
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return "零元整";
        }
        boolean negative = value.signum() < 0;
        value = value.abs();
        long integerPart = value.longValue();
        int cents = value.subtract(new BigDecimal(integerPart)).movePointRight(2).intValue();
        String result = integerToChinese(integerPart);
        if (integerPart > 0) {
            result += "元";
        }
        int jiao = cents / 10;
        int fen = cents % 10;
        if (jiao == 0 && fen == 0) {
            result += "整";
        } else if (jiao == 0) {
            result += "零" + DIGITS[fen] + "分";
        } else if (fen == 0) {
            result += DIGITS[jiao] + "角整";
        } else {
            result += DIGITS[jiao] + "角" + DIGITS[fen] + "分";
        }
        return negative ? "负" + result : result;
    }

    private static String integerToChinese(long number) {
        if (number == 0) {
            return "零";
        }
        StringBuilder builder = new StringBuilder();
        int sectionIndex = 0;
        while (number > 0) {
            int section = (int) (number % 10000);
            if (section != 0) {
                String sectionText = sectionToChinese(section);
                builder.insert(0, sectionText + SECTIONS[sectionIndex]);
            } else if (builder.length() > 0 && !builder.toString().startsWith("零")) {
                builder.insert(0, "零");
            }
            number /= 10000;
            sectionIndex++;
        }
        return builder.toString();
    }

    private static String sectionToChinese(int section) {
        StringBuilder builder = new StringBuilder();
        int unitIndex = 0;
        int value = section;
        boolean needZero = false;
        while (value > 0) {
            int digit = value % 10;
            if (digit == 0) {
                if (builder.length() > 0) {
                    needZero = true;
                }
            } else {
                if (needZero) {
                    builder.insert(0, "零");
                    needZero = false;
                }
                builder.insert(0, DIGITS[digit] + UNITS[unitIndex]);
            }
            value /= 10;
            unitIndex++;
        }
        return builder.toString();
    }
}
