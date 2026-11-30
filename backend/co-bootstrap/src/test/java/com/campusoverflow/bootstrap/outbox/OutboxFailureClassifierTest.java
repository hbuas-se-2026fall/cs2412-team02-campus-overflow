package com.campusoverflow.bootstrap.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class OutboxFailureClassifierTest {

    @Test
    void missingEventClassIsPermanent() {
        assertThat(OutboxFailureClassifier.isPermanent(new ClassNotFoundException("x"))).isTrue();
    }

    @Test
    void walkingSkeletonStubIsPermanent() {
        assertThat(OutboxFailureClassifier.isPermanent(new UnsupportedOperationException("TODO(S3)"))).isTrue();
    }

    @Test
    void malformedPayloadIsPermanent() {
        assertThat(OutboxFailureClassifier.isPermanent(new JsonProcessingException("bad json") {
        })).isTrue();
    }

    @Test
    void transientDatabaseFailureIsRetryable() {
        assertThat(OutboxFailureClassifier.isPermanent(new RuntimeException(new SQLException("deadlock"))))
                .isFalse();
    }

    @Test
    void wrappedPermanentFailureIsDetected() {
        assertThat(OutboxFailureClassifier.isPermanent(
                new RuntimeException("listener failed", new UnsupportedOperationException("stub")))).isTrue();
    }
}