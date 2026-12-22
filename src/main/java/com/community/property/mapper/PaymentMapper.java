package com.community.property.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.community.property.entity.Payment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {

    @Select("SELECT COALESCE(SUM(amount), 0) FROM payment ${ew.customSqlSegment}")
    BigDecimal sumAmount(@Param(Constants.WRAPPER) Wrapper<Payment> wrapper);

    @Select("SELECT * FROM payment WHERE payment_no = #{paymentNo} LIMIT 1")
    Payment selectByPaymentNo(@Param("paymentNo") String paymentNo);

    @Select("""
            SELECT pay_method AS payMethod, COUNT(*) AS cnt, COALESCE(SUM(amount), 0) AS amount
            FROM payment
            WHERE pay_status = 'SUCCESS'
            GROUP BY pay_method
            """)
    List<Map<String, Object>> sumGroupByMethod();
}
