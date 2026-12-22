package com.community.property.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("金额工具测试：BigDecimal 计算与收据大写")
class MoneyUtilsTest {

    @Test
    @DisplayName("金额保留两位小数并四舍五入")
    void shouldScaleAmount() {
        assertThat(MoneyUtils.scale(new BigDecimal("161.105"))).isEqualByComparingTo("161.11");
        assertThat(MoneyUtils.scale(null)).isEqualByComparingTo("0.00");
        assertThat(MoneyUtils.scale(new BigDecimal("100"))).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("金额比较不使用 equals 而使用 compareTo")
    void shouldCompareIgnoringScale() {
        assertThat(MoneyUtils.eq(new BigDecimal("161.1"), new BigDecimal("161.10"))).isTrue();
        assertThat(MoneyUtils.eq(new BigDecimal("161.10"), new BigDecimal("161.11"))).isFalse();
    }

    @Test
    @DisplayName("人民币金额大写转换")
    void shouldConvertToChinese() {
        assertThat(MoneyUtils.toChinese(new BigDecimal("216.00"))).isEqualTo("贰佰壹拾陆元整");
        assertThat(MoneyUtils.toChinese(new BigDecimal("100.00"))).isEqualTo("壹佰元整");
        assertThat(MoneyUtils.toChinese(new BigDecimal("161.10"))).isEqualTo("壹佰陆拾壹元壹角整");
        assertThat(MoneyUtils.toChinese(new BigDecimal("98.05"))).isEqualTo("玖拾捌元零伍分");
        assertThat(MoneyUtils.toChinese(new BigDecimal("0.00"))).isEqualTo("零元整");
        assertThat(MoneyUtils.toChinese(new BigDecimal("1200.00"))).isEqualTo("壹仟贰佰元整");
    }
}
