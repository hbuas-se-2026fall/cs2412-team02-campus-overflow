package com.campusoverflow.discovery.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.campusoverflow.discovery.domain.search.SearchDocument;
import com.campusoverflow.discovery.domain.search.SearchHit;
import com.campusoverflow.discovery.domain.search.SearchIndex;
import com.campusoverflow.discovery.domain.search.SearchPort;
import com.campusoverflow.discovery.domain.search.SearchQuery;
import com.campusoverflow.identity.api.CourseSummary;
import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.qa.api.event.AnswerAcceptedEvent;
import com.campusoverflow.qa.api.event.AnswerSubmittedEvent;
import com.campusoverflow.qa.api.event.ContentDeletedEvent;
import com.campusoverflow.qa.api.event.QuestionEditedEvent;
import com.campusoverflow.qa.api.event.QuestionPostedEvent;
import com.campusoverflow.qa.api.event.VoteCastEvent;
import com.campusoverflow.reputation.api.event.BountyAwardedEvent;
import com.campusoverflow.reputation.api.event.BountyClosedEvent;
import com.campusoverflow.reputation.api.event.BountyOpenedEvent;
import com.campusoverflow.shared.event.ProcessedEventStore;
import com.campusoverflow.shared.page.PageResult;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearchIndexProjectorIdempotencyTest {

    private static final Instant AT = Instant.parse("2026-11-26T00:00:00Z");

    private RecordingIndex index;
    private SearchIndexProjector projector;

    @BeforeEach
    void setUp() {
        index = new RecordingIndex();
        projector = new SearchIndexProjector(index, new SeenStore());
    }

    @Test
    void duplicateQuestionPostingIsIgnored() {
        QuestionPostedEvent event = new QuestionPostedEvent("evt-1", AT, 10L, 1L, 2L, "标题", "正文", List.of("tag"));

        projector.on(event);
        projector.on(event);

        assertThat(index.inserts).isEqualTo(1);
    }

    @Test
    void duplicateQuestionEditingIsIgnored() {
        QuestionEditedEvent event = new QuestionEditedEvent("evt-2", AT, 10L, "新标题", "新正文", List.of("a"));

        projector.on(event);
        projector.on(event);

        assertThat(index.textUpdates).isEqualTo(1);
    }

    @Test
    void duplicateAnswerSubmissionIsIgnored() {
        AnswerSubmittedEvent event = new AnswerSubmittedEvent("evt-3", AT, 100L, 10L, 5L, 1L, "标题");

        projector.on(event);
        projector.on(event);

        assertThat(index.answerDeltas).isEqualTo(1);
    }

    @Test
    void duplicateContentDeletionIsIgnored() {
        ContentDeletedEvent event = new ContentDeletedEvent("evt-4", AT, "QUESTION", 10L, 10L);

        projector.on(event);
        projector.on(event);

        assertThat(index.deleted).isEqualTo(1);
    }

    @Test
    void duplicateAcceptanceIsIgnored() {
        AnswerAcceptedEvent event = new AnswerAcceptedEvent("evt-6", AT, 100L, 10L, 5L, 1L, 1L, "标题");

        projector.on(event);
        projector.on(event);

        assertThat(index.accepted).isEqualTo(1);
    }

    @Test
    void duplicateVoteIsIgnored() {
        VoteCastEvent event = new VoteCastEvent("evt-7", AT, "QUESTION", 10L, 1L, 2L, 10L, 1, -1);

        projector.on(event);
        projector.on(event);

        assertThat(index.scoreDeltas).isEqualTo(1);
    }

    @Test
    void duplicateBountyEventsAreIgnored() {
        BountyOpenedEvent opened = new BountyOpenedEvent("evt-8", AT, 200L, 10L, 1L, 30, AT.plusSeconds(3600));
        BountyAwardedEvent awarded = new BountyAwardedEvent("evt-9", AT, 200L, 10L, 1L, 5L, 30);
        BountyClosedEvent closed = new BountyClosedEvent("evt-10", AT, 200L, 10L, 1L, 30);

        projector.on(opened);
        projector.on(opened);
        projector.on(awarded);
        projector.on(awarded);
        projector.on(closed);
        projector.on(closed);

        assertThat(index.bountyFlags).isEqualTo(3);
    }

    @Test
    void relatedWithNonPositiveLimitSkipsIndexLookup() {
        SearchPort unusedPort = query -> {
            throw new AssertionError("limit<=0 时不应触发检索");
        };
        DiscoveryQueryService service = new DiscoveryQueryService(unusedPort, index, new UnusedIdentity());

        assertThat(service.related(10L, 0)).isEmpty();
        assertThat(index.tagLookups).isZero();
    }

    private static final class SeenStore implements ProcessedEventStore {

        private final Set<String> seen = new HashSet<>();

        @Override
        public boolean markProcessed(String eventId, String consumer) {
            return seen.add(eventId);
        }
    }

    private static final class RecordingIndex implements SearchIndex {

        private int inserts;
        private int textUpdates;
        private int answerDeltas;
        private int scoreDeltas;
        private int accepted;
        private int bountyFlags;
        private int deleted;
        private int tagLookups;

        @Override
        public void insert(SearchDocument document) {
            inserts++;
        }

        @Override
        public void updateText(long questionId, String title, String bodyText, List<String> tags, Instant at) {
            textUpdates++;
        }

        @Override
        public void adjustAnswerCount(long questionId, int delta, Instant at) {
            answerDeltas++;
        }

        @Override
        public void adjustScore(long questionId, int delta) {
            scoreDeltas++;
        }

        @Override
        public void markAccepted(long questionId, Instant at) {
            accepted++;
        }

        @Override
        public void setBountyOpen(long questionId, boolean open) {
            bountyFlags++;
        }

        @Override
        public void markDeleted(long questionId) {
            deleted++;
        }

        @Override
        public List<String> findTags(long questionId) {
            tagLookups++;
            return List.of();
        }

        @Override
        public List<RelatedCandidate> findCandidatesSharingTags(long questionId, List<String> tags, int limit) {
            return List.of();
        }
    }

    private static final class UnusedIdentity implements IdentityApi {

        @Override
        public Optional<UserSummary> findUser(long userId) {
            throw new AssertionError("limit<=0 时不应查询用户");
        }

        @Override
        public Map<Long, UserSummary> findUsers(Collection<Long> userIds) {
            throw new AssertionError("limit<=0 时不应查询用户");
        }

        @Override
        public Optional<UserSummary> findByDisplayName(String displayName) {
            throw new AssertionError("limit<=0 时不应查询用户");
        }

        @Override
        public Optional<CourseSummary> findCourse(long courseId) {
            throw new AssertionError("limit<=0 时不应查询课程");
        }

        @Override
        public boolean canManageCourse(long userId, Long courseId) {
            throw new AssertionError("limit<=0 时不应检查权限");
        }
    }
}
