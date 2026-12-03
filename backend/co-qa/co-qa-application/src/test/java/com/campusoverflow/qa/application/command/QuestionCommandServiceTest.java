package com.campusoverflow.qa.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.qa.api.event.ContentDeletedEvent;
import com.campusoverflow.qa.api.event.QuestionEditedEvent;
import com.campusoverflow.qa.api.event.QuestionPostedEvent;
import com.campusoverflow.qa.application.port.ContentRenderer;
import com.campusoverflow.qa.application.port.QuestionListCache;
import com.campusoverflow.qa.domain.MarkdownBody;
import com.campusoverflow.qa.domain.Question;
import com.campusoverflow.qa.domain.QuestionRepository;
import com.campusoverflow.qa.domain.TagRepository;
import com.campusoverflow.qa.domain.Tags;
import com.campusoverflow.qa.domain.Title;
import com.campusoverflow.shared.audit.AuditTrail;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.domain.NotFoundException;
import com.campusoverflow.shared.event.IntegrationEvent;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("unchecked")
class QuestionCommandServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T06:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final Actor ming = new Actor(1, "小明", Role.STUDENT);

    private QuestionRepository questions;
    private TagRepository tags;
    private IdentityApi identity;
    private IntegrationEventPublisher events;
    private ContentRenderer renderer;
    private QuestionListCache cache;
    private AuditTrail audit;
    private QuestionCommandService service;

    @BeforeEach
    void setUp() {
        questions = mock(QuestionRepository.class);
        tags = mock(TagRepository.class);
        identity = mock(IdentityApi.class);
        events = mock(IntegrationEventPublisher.class);
        renderer = mock(ContentRenderer.class);
        cache = mock(QuestionListCache.class);
        audit = mock(AuditTrail.class);
        service = new QuestionCommandService(questions, tags, identity, events, renderer, cache, audit, clock);
        when(renderer.toPlainText(anyString(), anyInt())).thenReturn("纯文本摘要");
        when(questions.save(any(Question.class))).thenAnswer(invocation -> {
            Question q = invocation.getArgument(0);
            if (q.id() == null) {
                q.assignId(10L);
            }
            return q;
        });
    }

    @Test
    void postCapturesEventAndTagUsage() {
        long id = service.post(ming, new PostQuestionCommand(100L, "红黑树插入后如何判断旋转方向？",
                "插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？", List.of("数据结构", "红黑树")));

        ArgumentCaptor<IntegrationEvent> eventCaptor = ArgumentCaptor.forClass(IntegrationEvent.class);
        verify(events).publish(eventCaptor.capture());
        QuestionPostedEvent e = (QuestionPostedEvent) eventCaptor.getValue();
        assertThat(e.questionId()).isEqualTo(10L);
        assertThat(e.authorId()).isEqualTo(1L);
        assertThat(e.courseId()).isEqualTo(100L);
        assertThat(e.title()).isEqualTo("红黑树插入后如何判断旋转方向？");
        assertThat(e.tags()).containsExactly("数据结构", "红黑树");
        assertThat(e.eventId()).isNotBlank();
        assertThat(e.occurredAt()).isEqualTo(NOW);

        ArgumentCaptor<Collection<String>> tagCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(tags).adjustUsage(tagCaptor.capture(), eq(1));
        assertThat(tagCaptor.getValue()).containsExactly("数据结构", "红黑树");

        verify(questions).save(any(Question.class));
        verify(cache).invalidateAll();
        assertThat(id).isEqualTo(10L);
    }

    @Test
    void editOnlyAdjustsChangedTags() {
        Question existing = Question.post(1L, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构", "红黑树")), NOW);
        existing.assignId(10L);
        when(questions.findById(10L)).thenReturn(Optional.of(existing));
        when(identity.canManageCourse(anyLong(), any())).thenReturn(false);

        service.edit(ming, 10L, new EditQuestionCommand("红黑树插入后的旋转规则是什么？",
                "补充一个完整反例，说明仅靠变色无法修复黑高。", List.of("数据结构", "avl")));

        ArgumentCaptor<Collection<String>> removed = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<Collection<String>> added = ArgumentCaptor.forClass(Collection.class);
        verify(tags).adjustUsage(removed.capture(), eq(-1));
        verify(tags).adjustUsage(added.capture(), eq(1));
        assertThat(removed.getValue()).containsExactly("红黑树");
        assertThat(added.getValue()).containsExactly("avl");

        ArgumentCaptor<IntegrationEvent> eventCaptor = ArgumentCaptor.forClass(IntegrationEvent.class);
        verify(events).publish(eventCaptor.capture());
        QuestionEditedEvent e = (QuestionEditedEvent) eventCaptor.getValue();
        assertThat(e.questionId()).isEqualTo(10L);
        assertThat(e.title()).isEqualTo("红黑树插入后的旋转规则是什么？");
        assertThat(e.tags()).containsExactly("数据结构", "avl");
        verify(cache).invalidateAll();
    }

    @Test
    void deleteCapturesDeletedEventAndAudit() {
        Question existing = Question.post(1L, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构", "红黑树")), NOW);
        existing.assignId(10L);
        when(questions.findById(10L)).thenReturn(Optional.of(existing));
        when(identity.canManageCourse(anyLong(), any())).thenReturn(false);

        service.delete(ming, 10L);

        ArgumentCaptor<IntegrationEvent> eventCaptor = ArgumentCaptor.forClass(IntegrationEvent.class);
        verify(events).publish(eventCaptor.capture());
        ContentDeletedEvent e = (ContentDeletedEvent) eventCaptor.getValue();
        assertThat(e.targetType()).isEqualTo("QUESTION");
        assertThat(e.targetId()).isEqualTo(10L);
        assertThat(e.questionId()).isEqualTo(10L);

        verify(tags).adjustUsage(any(Collection.class), eq(-1));
        verify(audit).record(eq("QUESTION_DELETED"), eq(1L), eq("QUESTION"), eq("10"), anyString());
        verify(cache).invalidateAll();
    }

    @Test
    void missingQuestionIsNotFound() {
        when(questions.findById(999L)).thenReturn(Optional.empty());
        EditQuestionCommand cmd = new EditQuestionCommand("红黑树插入后的旋转规则是什么？",
                "补充一个完整反例，说明仅靠变色无法修复黑高。", List.of("数据结构"));
        assertThatThrownBy(() -> service.edit(ming, 999L, cmd))
                .isInstanceOfSatisfying(NotFoundException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-4001"));
    }

    @Test
    void strangerCannotEditOthersQuestion() {
        Question existing = Question.post(1L, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构")), NOW);
        existing.assignId(10L);
        when(questions.findById(10L)).thenReturn(Optional.of(existing));
        when(identity.canManageCourse(anyLong(), any())).thenReturn(false);

        EditQuestionCommand cmd = new EditQuestionCommand("红黑树插入后的旋转规则是什么？",
                "补充一个完整反例，说明仅靠变色无法修复黑高。", List.of("数据结构"));
        assertThatThrownBy(() -> service.edit(new Actor(2, "路人", Role.STUDENT), 10L, cmd))
                .isInstanceOfSatisfying(ForbiddenException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-2001"));
    }
}
