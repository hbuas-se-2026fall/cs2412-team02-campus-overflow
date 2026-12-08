package com.campusoverflow.qa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CommentBoundaryTest {

    private static final Instant NOW = Instant.parse("2026-10-01T08:00:00Z");

    @Test
    void bodyLengthIsOneTo600() {
        assertThatThrownBy(() -> Comment.post(TargetType.ANSWER, 50, 10, 1, null, "", NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-1006"));
        assertThatThrownBy(() -> Comment.post(TargetType.ANSWER, 50, 10, 1, null, "评".repeat(601), NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-1006"));
        assertThat(Comment.post(TargetType.ANSWER, 50, 10, 1, null, "评".repeat(600), NOW).body())
                .hasSize(600);
    }

    @Test
    void parentMustBePersisted() {
        Comment unsaved = Comment.post(TargetType.ANSWER, 50, 10, 1, null, "还没入库的父评论", NOW);
        assertThatThrownBy(() -> Comment.post(TargetType.ANSWER, 50, 10, 3, unsaved, "回复未入库评论", NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-1009"));
    }

    @Test
    void reconstituteKeepsAllFields() {
        Comment c = Comment.reconstitute(7L, TargetType.QUESTION, 10, 10, 5, 3L, "补充说明", NOW);
        assertThat(c.id()).isEqualTo(7L);
        assertThat(c.targetType()).isEqualTo(TargetType.QUESTION);
        assertThat(c.targetId()).isEqualTo(10L);
        assertThat(c.questionId()).isEqualTo(10L);
        assertThat(c.authorId()).isEqualTo(5L);
        assertThat(c.parentId()).isEqualTo(3L);
        assertThat(c.body()).isEqualTo("补充说明");
        assertThat(c.createdAt()).isEqualTo(NOW);
    }

    @Test
    void assignIdOnlyOnce() {
        Comment c = Comment.post(TargetType.QUESTION, 10, 10, 1, null, "顶层评论内容", NOW);
        assertThat(c.id()).isNull();
        c.assignId(9);
        assertThat(c.id()).isEqualTo(9L);
        assertThatThrownBy(() -> c.assignId(10)).isInstanceOf(IllegalStateException.class);
    }
}
