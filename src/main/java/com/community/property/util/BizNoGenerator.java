package com.community.property.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 业务编号生成：账单号、缴费流水号、收据号、工单号
 * 使用「业务前缀 + 时间戳 + 随机位」保证唯一，并配合数据库唯一索引兜底
 */
public final class BizNoGenerator {

    private static final DateTimeFormatter BILL_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private BizNoGenerator() {
    }

    public static String billNo(LocalDateTime time, String period) {
        return "B" + period.replace("-", "") + randomDigits(4) + time.format(DateTimeFormatter.ofPattern("ddHHmmss"));
    }

    public static String paymentNo(LocalDateTime time) {
        return "PAY" + time.format(BILL_FORMAT) + randomDigits(2);
    }

    public static String receiptNo(LocalDateTime time) {
        return "RCP" + time.format(BILL_FORMAT) + randomDigits(2);
    }

    public static String repairOrderNo(LocalDateTime time) {
        return "R" + time.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + randomDigits(4);
    }

    private static String randomDigits(int length) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            builder.append(ThreadLocalRandom.current().nextInt(10));
        }
        return builder.toString();
    }
}
