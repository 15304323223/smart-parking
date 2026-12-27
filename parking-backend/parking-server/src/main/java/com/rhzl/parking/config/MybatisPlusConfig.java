package com.rhzl.parking.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.rhzl.parking.common.tenant.TenantContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * MyBatis-Plus 配置：多租户 + 分页
 * <p>
 * 租户插件会自动给 select/update/delete 追加 tenant_id = ?，给 insert 补 tenant_id 列，
 * 业务代码不需要手写任何租户条件，也就不容易漏。
 */
@Configuration
public class MybatisPlusConfig {

    /** 不参与租户隔离的表：租户主表本身、账号表（登录时还没有租户上下文） */
    private static final Set<String> IGNORE_TABLES = Set.of("tenant", "sys_user", "sys_config");

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 租户插件必须在分页插件之前添加，否则 count 语句拿不到租户条件
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                return new LongValue(TenantContext.currentOrDefault());
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id";
            }

            @Override
            public boolean ignoreTable(String tableName) {
                return TenantContext.isIgnored()
                        || IGNORE_TABLES.contains(tableName == null ? "" : tableName.toLowerCase());
            }
        }));

        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(500L);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
