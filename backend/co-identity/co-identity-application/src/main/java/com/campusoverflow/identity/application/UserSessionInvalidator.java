package com.campusoverflow.identity.application;

/**
 * 清理某个用户全部在线会话的端口（PB-40 管理员禁用账号）。
 *
 * <p>应用层只依赖该端口，由基础设施/启动装配层用 Spring Session 的 Redis 索引实现；
 * 这样 domain 与 application 不直接依赖 Spring Session。</p>
 */
public interface UserSessionInvalidator {

    /**
     * 删除该用户名下的全部会话。
     *
     * @param username 登录名（Spring Security 的 principal name）
     * @return 实际删除的会话数量
     */
    int invalidateAll(String username);
}
