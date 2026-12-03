package com.campusoverflow.qa.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.qa.api.event.CommentPostedEvent;
import com.campusoverflow.qa.domain.Answer;
import com.campusoverflow.qa.domain.AnswerRepository;
import com.campusoverflow.qa.domain.Comment;
import com.campusoverflow.qa.domain.CommentRepository;
import com.campusoverflow.qa.domain.MarkdownBody;
import com.campusoverflow.qa.domain.Question;
import com.campusoverflow.qa.domain.QuestionRepository;
import com.campusoverflow.qa.domain.Tags;
import com.campusoverflow.qa.domain.TargetType;
import com.campusoverflow.qa.domain.Title;
import com.campusoverflow.shared.domain.NotFoundException;
import com.campusoverflow.shared.event.IntegrationEvent;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T06:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final Actor ming = new Actor(1, "小明", Role.STUDENT);

    private CommentRepository comments;
    private QuestionRepository questions;
    private AnswerRepository answers;
    private IntegrationEventPublisher events;
    private CommentService service;

    @BeforeEach
    void setUp() {
        comments = mock(CommentRepository.class);
        questions = mock(QuestionRepository.class);
        answers = mock(AnswerRepository.class);
        events = mock(IntegrationEventPublisher.class);
        service = new CommentService(comments, questions, answers, events, clock);
        when(comments.save(any(Comment.class))).thenAnswer(invocation -> {
            Comment c = invocation.getArgument(0);
            if (c.id() == null) {
                c.assignId(7L);
            }
            return c;
        });
    }

    @Test
    void commentOnQuestionCapturesEvent() {
        Question q = Question.post(1L, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构")), NOW);
        q.assignId(10L);
        when(questions.findById(10L)).thenReturn(Optional.of(q));

        long id = service.post(ming, new PostCommentCommand(TargetType.QUESTION, 10L, null, "补充一句：先变色再旋转。"));

        ArgumentCaptor<IntegrationEvent> captor = ArgumentCaptor.forClass(IntegrationEvent.class);
        verify(events).publish(captor.capture());
        CommentPostedEvent e = (CommentPostedEvent) captor.getValue();
        assertThat(e.commentId()).isEqualTo(7L);
        assertThat(e.questionId()).isEqualTo(10L);
        assertThat(e.authorId()).isEqualTo(1L);
        assertThat(e.body()).isEqualTo("补充一句：先变色再旋转。");
        verify(comments).save(any(Comment.class));
        assertThat(id).isEqualTo(7L);
    }

    @Test
    void replyUnderAnswerResolvesQuestionIdFromAnswer() {
        Answer a = Answer.reconstitute(50L, 20L, 3, MarkdownBody.ofAnswer("看叔叔节点的颜色和插入位置。"), 0,
                null, NOW, NOW, null, 0);
        when(answers.findById(50L)).thenReturn(Optional.of(a));

        service.post(ming, new PostCommentCommand(TargetType.ANSWER, 50L, null, "这个解释很到位，谢谢。"));

        ArgumentCaptor<IntegrationEvent> captor = ArgumentCaptor.forClass(IntegrationEvent.class);
        verify(events).publish(captor.capture());
        CommentPostedEvent e = (CommentPostedEvent) captor.getValue();
        assertThat(e.questionId()).isEqualTo(20L);
    }

    @Test
    void missingParentCommentIsNotFound() {
        Question q = Question.post(1L, 100L, new Title("红黑树插入后如何判断旋转方向？"),
                MarkdownBody.ofQuestion("插入节点后出现连续红色节点，什么时候左旋、什么时候右旋？"),
                Tags.of(List.of("数据结构")), NOW);
        q.assignId(10L);
        when(questions.findById(10L)).thenReturn(Optional.of(q));
        when(comments.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.post(ming,
                new PostCommentCommand(TargetType.QUESTION, 10L, 99L, "回复一个不存在的父评论")))
                .isInstanceOfSatisfying(NotFoundException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-4003"));
    }

    @Test
    void missingTargetIsNotFound() {
        assertThatThrownBy(() -> service.post(ming,
                new PostCommentCommand(TargetType.QUESTION, 11L, null, "评论一个不存在的问题")))
                .isInstanceOfSatisfying(NotFoundException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-4001"));
        assertThatThrownBy(() -> service.post(ming,
                new PostCommentCommand(TargetType.ANSWER, 51L, null, "评论一个不存在的回答")))
                .isInstanceOfSatisfying(NotFoundException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-4002"));
    }
}
