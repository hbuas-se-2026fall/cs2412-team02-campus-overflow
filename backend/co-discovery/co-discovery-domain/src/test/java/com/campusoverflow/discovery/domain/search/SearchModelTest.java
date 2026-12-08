package com.campusoverflow.discovery.domain.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SearchModelTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Test
    void searchDocumentCopiesTagsDefensively() {
        List<String> tags = new ArrayList<>(List.of("spring-boot", "flyway"));
        SearchDocument document = new SearchDocument(1L, 2L, 3L, "标题", "正文", tags, NOW);

        tags.add("数据库");

        assertThat(document.tags()).containsExactly("spring-boot", "flyway");
        assertThat(document.questionId()).isEqualTo(1L);
        assertThat(document.courseId()).isEqualTo(2L);
        assertThat(document.authorId()).isEqualTo(3L);
        assertThatThrownBy(() -> document.tags().add("x")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void searchHitExposesAllFields() {
        SearchHit hit = new SearchHit(11L, "如何回滚 Flyway 迁移", "checksum mismatch", List.of("flyway"), 1L,
                7L, 12, 3, true, false, NOW);

        assertThat(hit.questionId()).isEqualTo(11L);
        assertThat(hit.title()).isEqualTo("如何回滚 Flyway 迁移");
        assertThat(hit.snippet()).isEqualTo("checksum mismatch");
        assertThat(hit.tags()).containsExactly("flyway");
        assertThat(hit.courseId()).isEqualTo(1L);
        assertThat(hit.authorId()).isEqualTo(7L);
        assertThat(hit.score()).isEqualTo(12);
        assertThat(hit.answerCount()).isEqualTo(3);
        assertThat(hit.accepted()).isTrue();
        assertThat(hit.bountyOpen()).isFalse();
        assertThat(hit.createdAt()).isEqualTo(NOW);
    }
}
