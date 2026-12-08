package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.campusoverflow.reputation.domain.LedgerRepository;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private LedgerRepository ledger;

    private ReconciliationService service;

    @BeforeEach
    void setUp() {
        service = new ReconciliationService(accounts, ledger);
    }

    @Test
    void reportsAccountWhoseReputationDiffersFromLedgerSum() {
        when(ledger.sumByUser()).thenReturn(Map.of(1L, 30L, 2L, 8L));
        when(accounts.findAll()).thenReturn(List.of(
                ReputationAccount.reconstitute(1L, 30, 0, 0, 1),
                ReputationAccount.reconstitute(2L, 5, 0, 0, 1)));

        List<ReconciliationService.Mismatch> mismatches = service.reconcile();

        assertThat(mismatches).singleElement().satisfies(mismatch -> {
            assertThat(mismatch.userId()).isEqualTo(2L);
            assertThat(mismatch.accountReputation()).isEqualTo(5);
            assertThat(mismatch.ledgerSum()).isEqualTo(8L);
        });
    }

    @Test
    void treatsMissingLedgerEntriesAsZero() {
        when(ledger.sumByUser()).thenReturn(Map.of());
        when(accounts.findAll()).thenReturn(List.of(ReputationAccount.reconstitute(4L, 12, 0, 0, 1)));

        assertThat(service.reconcile()).singleElement().satisfies(mismatch -> {
            assertThat(mismatch.userId()).isEqualTo(4L);
            assertThat(mismatch.ledgerSum()).isZero();
        });
    }

    @Test
    void returnsEmptyListWhenEveryAccountBalances() {
        when(ledger.sumByUser()).thenReturn(Map.of(1L, 30L, 2L, 5L));
        when(accounts.findAll()).thenReturn(List.of(
                ReputationAccount.reconstitute(1L, 30, 0, 0, 1),
                ReputationAccount.reconstitute(2L, 5, 0, 0, 1)));

        assertThat(service.reconcile()).isEmpty();
    }
}
