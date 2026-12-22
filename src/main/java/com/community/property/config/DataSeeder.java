package com.community.property.config;

import com.community.property.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * 演示数据初始化：数据库表为空时自动执行 db/demo-data.sql
 * 仅当 sys_user 无数据时导入，重复启动不会重复插入
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final DataSource dataSource;
    private final SysUserMapper userMapper;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Long count = userMapper.selectCount(null);
            if (count != null && count > 0) {
                log.info("检测到已有数据（用户数 {}），跳过演示数据初始化", count);
                return;
            }
            ClassPathResource resource = new ClassPathResource("db/demo-data.sql");
            try (Connection connection = dataSource.getConnection()) {
                ScriptUtils.executeSqlScript(connection, resource);
            }
            log.info("演示数据初始化完成，默认账号 admin / finance / service / repair01 / owner01，密码均为 123456");
        } catch (Exception ex) {
            log.error("演示数据初始化失败，请检查数据库表是否已创建（MySQL 环境请先执行 db/mysql/schema.sql）", ex);
        }
    }
}
