package com.hxf.exambackend01.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动自检：在应用对外服务前真正取一次数据库连接。
 *
 * <p>连接池是懒初始化的，配置错误时应用也可能打印 Started，
 * 直到第一位用户登录才抛出 500。这里主动执行 SELECT 1，让配置问题在启动阶段就失败，
 * 并在日志里给出明确提示。</p>
 */
@Component
public class StartupSelfCheck implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupSelfCheck.class);

    private final JdbcTemplate jdbcTemplate;

    public StartupSelfCheck(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            log.info("数据库连接自检通过");
        } catch (Exception e) {
            log.error("数据库连接自检失败，请检查外部配置与数据库服务：{}", e.getMessage());
            throw new IllegalStateException("数据库连接自检失败", e);
        }
    }
}
