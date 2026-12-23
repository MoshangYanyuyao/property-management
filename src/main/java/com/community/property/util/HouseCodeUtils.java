package com.community.property.util;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 房屋编号规则：{小区码}-{3位楼栋号}-{房号}，例如 YGHY-001-1201
 * 小区码固定（单小区部署），楼栋号 001 表示 1 栋，房号 1201 表示 12 层 01 室，楼层由房号自动推导。
 */
public final class HouseCodeUtils {

    private static final Pattern PATTERN = Pattern.compile("^([A-Za-z]{2,8})-(\\d{3})-(\\d{3,4})$");

    private HouseCodeUtils() {
    }

    public record Parsed(String communityCode, int buildingNo, String roomNo, int floorNo) {
    }

    public static Optional<Parsed> parse(String houseNo) {
        if (houseNo == null) {
            return Optional.empty();
        }
        Matcher matcher = PATTERN.matcher(houseNo.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String roomNo = matcher.group(3);
        return Optional.of(new Parsed(matcher.group(1).toUpperCase(),
                Integer.parseInt(matcher.group(2)), roomNo, floorOf(roomNo)));
    }

    /** 房号推导楼层：1201 → 12 层，101 → 1 层 */
    public static int floorOf(String roomNo) {
        int value = Integer.parseInt(roomNo);
        return roomNo.length() >= 3 ? value / 100 : value;
    }

    public static String compose(String communityCode, int buildingNo, String roomNo) {
        return String.format("%s-%03d-%s", communityCode.toUpperCase(), buildingNo, roomNo);
    }

    public static String rule(String communityCode) {
        return String.format("房屋编号格式为 %s-001-1201（小区码-3位楼栋号-房号），房号 1201 表示 12 层 01 室", communityCode);
    }
}
