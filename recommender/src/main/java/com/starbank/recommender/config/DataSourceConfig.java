package com.starbank.recommender.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class DataSourceConfig {

    // Основной DataSource для JPA (PostgreSQL) — Spring подхватит его как spring.datasource
    @Primary
    @Bean
    public DataSource dataSource(
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password) {

        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setDriverClassName("org.postgresql.Driver");
        return ds;
    }

    // Источник данных для транзакций (H2) — ТОЛЬКО ЧТЕНИЕ через JdbcTemplate
    @Bean(name = "transactionsDataSource")
    public DataSource transactionsDataSource(
            @Value("${spring.h2-transactions.url}") String url,
            @Value("${spring.h2-transactions.username}") String username,
            @Value("${spring.h2-transactions.password}") String password) {

        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setDriverClassName("org.h2.Driver");
        return ds;
    }

    // Бин JdbcTemplate специально для H2
    @Bean(name = "transactionsJdbcTemplate")
    public JdbcTemplate transactionsJdbcTemplate(@Qualifier("transactionsDataSource") DataSource ds) {
        return new JdbcTemplate(ds);
    }
}