package com.community.property.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.community.property.entity.Bill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface BillMapper extends BaseMapper<Bill> {

    @Select("SELECT COALESCE(SUM(receivable_amount), 0) FROM bill ${ew.customSqlSegment}")
    BigDecimal sumReceivable(@Param(Constants.WRAPPER) Wrapper<Bill> wrapper);

    @Select("SELECT COALESCE(SUM(paid_amount), 0) FROM bill ${ew.customSqlSegment}")
    BigDecimal sumPaid(@Param(Constants.WRAPPER) Wrapper<Bill> wrapper);

    @Select("SELECT COALESCE(SUM(discount_amount), 0) FROM bill ${ew.customSqlSegment}")
    BigDecimal sumDiscount(@Param(Constants.WRAPPER) Wrapper<Bill> wrapper);

    @Select("SELECT COALESCE(SUM(late_fee), 0) FROM bill ${ew.customSqlSegment}")
    BigDecimal sumLateFee(@Param(Constants.WRAPPER) Wrapper<Bill> wrapper);

    @Select("SELECT status AS status, COUNT(*) AS cnt FROM bill WHERE deleted = 0 GROUP BY status")
    List<Map<String, Object>> countGroupByStatus();

    @Select("""
            SELECT period AS period,
                   COALESCE(SUM(receivable_amount), 0) AS receivable,
                   COALESCE(SUM(paid_amount), 0) AS received
            FROM bill
            WHERE deleted = 0 AND status <> 'VOID' AND period >= #{startPeriod}
            GROUP BY period
            ORDER BY period
            """)
    List<Map<String, Object>> selectPeriodTrend(@Param("startPeriod") String startPeriod);
}
