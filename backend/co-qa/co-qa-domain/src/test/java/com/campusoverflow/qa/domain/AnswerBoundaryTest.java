package com.campusoverflow.qa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnswerBoundaryTest {

    private static final Instant NOW = QuestionTest.NOW;
    private static final Actor AUTHOR = new Actor(3, "回答者", Role.STUDENT);

    @Test
    void cannotSubmitToUnpersistedQuestion() {
        Question q = Question.post(1, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构")), NOW);
        assertThatThrownBy(() -> Answer.submit(q, 3, MarkdownBody.ofAnswer("先看叔叔节点颜色再决定。"), NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2007"));
    }

    @Test
    void cannotSubmitToDeletedQuestion() {
        Question q = QuestionTest.persistedQuestion();
        q.softDelete(QuestionTest.ASKER, false, NOW);
        assertThatThrownBy(() -> Answer.submit(q, 3, MarkdownBody.ofAnswer("这个问题已经删除不能再答。"), NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2006"));
    }

    @Test
    void submitInitializesAggregateState() {
        Question q = QuestionTest.persistedQuestion();
        Answer a = Answer.submit(q, 3, MarkdownBody.ofAnswer("看叔叔节点的颜色和插入位置。"), NOW);
        assertThat(a.id()).isNull();
        assertThat(a.questionId()).isEqualTo(q.id());
        assertThat(a.authorId()).isEqualTo(3L);
        assertThat(a.score()).isZero();
        assertThat(a.endorsedBy()).isNull();
        assertThat(a.deletedAt()).isNull();
        assertThat(a.createdAt()).isEqualTo(NOW);
        assertThat(a.updatedAt()).isEqualTo(NOW);
        assertThat(a.version()).isZero();
        assertThat(a.isDeleted()).isFalse();
    }

    @Test
    void authorCanEditOwnAnswer() {
        Question q = QuestionTest.persistedQuestion();
        Answer a = QuestionTest.persistedAnswer(q, AUTHOR.userId(), 50);
        a.edit(AUTHOR, false, MarkdownBody.ofAnswer("补充一个图示，说明变色先于旋转。"), NOW.plusSeconds(30));
        assertThat(a.body().value()).contains("图示");
        assertThat(a.updatedAt()).isAfter(a.createdAt());
    }

    @Test
    void deletedAnswerCannotBeModifiedOrDeletedAgain() {
        Question q = QuestionTest.persistedQuestion();
        Answer a = QuestionTest.persistedAnswer(q, AUTHOR.userId(), 50);
        a.softDelete(AUTHOR, false, false, NOW);
        assertThatThrownBy(() -> a.edit(AUTHOR, false, MarkdownBody.ofAnswer("删除之后再改的回答内容"), NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2013"));
        assertThatThrownBy(() -> a.softDelete(AUTHOR, false, false, NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2013"));
    }

    @Test
    void nullActorWithoutCourseManagementIsForbidden() {
        Question q = QuestionTest.persistedQuestion();
        Answer a = QuestionTest.persistedAnswer(q, AUTHOR.userId(), 50);
        assertThatThrownBy(() -> a.edit(null, false, MarkdownBody.ofAnswer("没有身份的人想改回答"), NOW))
                .isInstanceOfSatisfying(ForbiddenException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2008"));
    }

    @Test
    void idCanOnlyBeAssignedOnce() {
        Question q = QuestionTest.persistedQuestion();
        Answer a = QuestionTest.persistedAnswer(q, AUTHOR.userId(), 50);
        assertThatThrownBy(() -> a.assignId(51))
                .isInstanceOfSatisfying(IllegalStateException.class,
                        ex -> assertThat(ex.getMessage()).contains("ID"));
    }
}
