package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.Receipt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReceiptMapper extends BaseMapper<Receipt> {

    @Select("SELECT * FROM receipt WHERE payment_no = #{paymentNo} LIMIT 1")
    Receipt selectByPaymentNo(@Param("paymentNo") String paymentNo);
}
