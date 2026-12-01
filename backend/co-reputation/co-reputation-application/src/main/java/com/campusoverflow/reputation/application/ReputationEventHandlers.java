package com.campusoverflow.reputation.application;

import com.campusoverflow.identity.api.event.UserRegisteredEvent;
import com.campusoverflow.qa.api.event.AnswerAcceptedEvent;
import com.campusoverflow.qa.api.event.AnswerEndorsedEvent;
import com.campusoverflow.qa.api.event.AnswerSubmittedEvent;
import com.campusoverflow.qa.api.event.VoteCastEvent;
import com.campusoverflow.reputation.domain.BadgeType;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.reputation.domain.ReputationReason;
import com.campusoverflow.reputation.domain.ReputationRulebook;

import java.util.Objects;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReputationEventHandlers {

    private final ReputationAccountRepository accounts;
    private final ReputationLedgerService ledgerService;
    private final BadgeService badges;
    private final BountyService bounties;

    public ReputationEventHandlers(ReputationAccountRepository accounts,
                                   ReputationLedgerService ledgerService,
                                   BadgeService badges,
                                   BountyService bounties) {
        this.accounts = accounts;
        this.ledgerService = ledgerService;
        this.badges = badges;
        this.bounties = bounties;
    }

    @EventListener
    @Transactional
    public void on(UserRegisteredEvent e) {
        // walking‑skeleton：开户业务逻辑完整领域代码已就绪；持久化调用等待后续迭代开启
        // ReputationAccount newAccount = ReputationAccount.open(e.userId(), ReputationRulebook.initialPoints(e.role()));
        // accounts.save(newAccount);
    }

    @EventListener
    @Transactional
    public void on(AnswerAcceptedEvent e) {
        final long answerAuthorId = e.answerAuthorId();
        final long questionAuthorId = e.questionAuthorId();
        // 自问自答不增加声誉
        if (!Objects.equals(answerAuthorId, questionAuthorId)) {
            ledgerService.record(answerAuthorId, e.eventId(), ReputationReason.ANSWER_ACCEPTED,15,"ANSWER", e.answerId());
        }
        // walking‑skeleton：悬赏结算业务，组员C后续实现
        // bounties.settleOnAccept(e.questionId(), e.answerId(), e.answerAuthorId(), e.eventId());
    }

    @EventListener
    @Transactional
    public void on(VoteCastEvent e) {
        int delta = ReputationRulebook.voteDelta(e.oldValue(), e.newValue());
        if(delta == 0) return;
        ledgerService.record(e.targetAuthorId(), e.eventId(), ReputationReason.ANSWER_VOTE, delta,"VOTE", 0L);
    }

    @EventListener
    @Transactional
    public void on(AnswerSubmittedEvent e) {
        // 待 co-qa 模块修好 IntegrationEvent 依赖后启用
        // final long answerAuthorId = e.answerAuthorId();
        // ledgerService.record(answerAuthorId, e.eventId(), ReputationReason.ANSWER_SUBMITTED,5,"ANSWER_SUBMIT", e.answerId());
    }

    @EventListener
    @Transactional
    public void on(AnswerEndorsedEvent e) {
        // 待 co-qa 模块修好 IntegrationEvent 依赖后启用
        // final long answerAuthorId = e.answerAuthorId();
        // ledgerService.record(answerAuthorId, e.eventId(), ReputationReason.ANSWER_ENDORSED,3,"ENDORSE", e.answerId());
    }
}
