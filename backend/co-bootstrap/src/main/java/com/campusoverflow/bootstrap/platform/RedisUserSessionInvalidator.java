package com.campusoverflow.bootstrap.platform;

import com.campusoverflow.identity.application.UserSessionInvalidator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

/**
 * 基于 Spring Session 的「主体名」索引清理某个用户的全部 Redis 会话（PB-40）。
 *
 * <p>依赖 {@code spring.session.redis.repository-type=indexed}，否则
 * {@link FindByIndexNameSessionRepository} 不会被 Spring Boot 装配；</p>
 *
 * <p>集成测试会排除 {@code SessionAutoConfiguration}（使用 MockHttpSession），
 * 因此这里用 {@link ObjectProvider} 延迟取 Bean：没有会话仓库时返回 0，不影响上下文启动。</p>
 */
@Component
public class RedisUserSessionInvalidator implements UserSessionInvalidator {

    private final ObjectProvider<FindByIndexNameSessionRepository<? extends Session>> sessions;

    public RedisUserSessionInvalidator(
            ObjectProvider<FindByIndexNameSessionRepository<? extends Session>> sessions) {
        this.sessions = sessions;
    }

    @Override
    public int invalidateAll(String username) {
        FindByIndexNameSessionRepository<? extends Session> repository = sessions.getIfAvailable();
        if (repository == null) {
            return 0;
        }
        var found = repository.findByPrincipalName(username);
        found.keySet().forEach(id -> repository.deleteById(id));
        return found.size();
    }
}
