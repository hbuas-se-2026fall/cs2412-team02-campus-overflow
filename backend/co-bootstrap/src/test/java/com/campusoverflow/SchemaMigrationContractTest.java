package com.campusoverflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.util.StreamUtils;

/**
 * 数据库迁移契约（实验六 · 成员C）：
 * 所有业务表只能由 Git 仓库内的版本化 Flyway 脚本创建，禁止 JPA 自动建表。
 * 该测试不依赖 Docker，作为 CI 中随时可跑的第一道门禁；真正的建表验证由
 * {@code CampusOverflowFlowIT}（Testcontainers MySQL 8）与清库演练完成。
 */
class SchemaMigrationContractTest {

    private static final Set<String> EXPECTED_TABLES = Set.of(
            "outbox_event", "processed_event", "audit_log",
            "id_user", "id_course", "id_course_member",
            "qa_question", "qa_question_tag", "qa_tag", "qa_answer", "qa_comment", "qa_vote",
            "rep_account", "rep_ledger", "rep_bounty", "rep_badge",
            "dis_search_doc", "dis_question_tag", "dis_notification");

    @Test
    void everyBusinessTableIsCreatedByAVersionedFlywayScript() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] scripts = resolver.getResources("classpath*:db/migration/*/*.sql");
        assertThat(scripts).as("五个限界上下文各有一份初始化脚本").hasSize(5);

        Set<String> created = new TreeSet<>();
        Pattern createTable = Pattern.compile("(?i)CREATE\\s+TABLE\\s+`?(\\w+)`?");
        for (Resource script : scripts) {
            String filename = script.getFilename();
            assertThat(filename).as("迁移脚本必须使用 V<version>__<description>.sql 命名")
                    .matches("V\\d+__.+\\.sql");
            String sql = StreamUtils.copyToString(script.getInputStream(), StandardCharsets.UTF_8);
            Matcher matcher = createTable.matcher(sql);
            while (matcher.find()) {
                created.add(matcher.group(1).toLowerCase());
            }
        }
        assertThat(created).containsExactlyInAnyOrderElementsOf(EXPECTED_TABLES);
    }

    @Test
    void hibernateMustNotOwnTheSchema() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource config = resolver.getResource("classpath:application.yml");
        String yml = StreamUtils.copyToString(config.getInputStream(), StandardCharsets.UTF_8);

        assertThat(yml).contains("ddl-auto: none");
        assertThat(yml).containsPattern("locations:.*platform");
        assertThat(yml).containsPattern("locations:.*identity");
        assertThat(yml).containsPattern("locations:.*qa");
        assertThat(yml).containsPattern("locations:.*reputation");
        assertThat(yml).containsPattern("locations:.*discovery");
    }
}