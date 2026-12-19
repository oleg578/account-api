package org.devcorner.accountapi.login;

import org.devcorner.accountapi.account.AccountJpaRepository;
import org.devcorner.accountapi.dto.CursorPageDTO;
import org.devcorner.accountapi.login.dto.LoginHistoryDTO;
import org.devcorner.accountapi.pagination.CursorCodec;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class LoginHistoryService {

    private final LoginHistoryJpaRepository loginHistoryJpaRepository;
    private final AccountJpaRepository accountJpaRepository;
    private final ApplicationEventPublisher eventPublisher;

    public LoginHistoryService(LoginHistoryJpaRepository loginHistoryJpaRepository,
                               AccountJpaRepository accountJpaRepository,
                               ApplicationEventPublisher eventPublisher) {
        this.loginHistoryJpaRepository = loginHistoryJpaRepository;
        this.accountJpaRepository = accountJpaRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * @param cursor {@code nextCursor} of the previous page, or {@code null} for the first page
     * @return the account's logins, newest first; an empty page if no account has this id
     */
    @Transactional(readOnly = true)
    public CursorPageDTO<LoginHistoryDTO> findByAccountId(Long accountId, String cursor, int size) {
        return CursorPageDTO.of(findRows(accountId, cursor, Limit.of(size + 1)), size, LoginHistoryService::cursorOf);
    }

    private List<LoginHistoryDTO> findRows(Long accountId, String cursor, Limit limit) {
        if (cursor == null) {
            return loginHistoryJpaRepository.findByAccountIdOrderByLoggedAtDescIdDesc(accountId, limit);
        }
        long[] keys = CursorCodec.decode(cursor, 2);
        Instant loggedAt = Instant.EPOCH.plus(keys[0], ChronoUnit.MICROS);
        return loginHistoryJpaRepository.findByAccountIdAfter(accountId, loggedAt, keys[1], limit);
    }

    // Microseconds are the full precision of TIMESTAMPTZ, so the cursor identifies the row exactly.
    private static String cursorOf(LoginHistoryDTO login) {
        return CursorCodec.encode(ChronoUnit.MICROS.between(Instant.EPOCH, login.loggedAt()), login.id());
    }

    /**
     * Records the login and, once the transaction commits, sends an {@link AccountLoginEvent} to Kafka.
     *
     * @return the recorded login, or empty if no account has this id
     */
    @Transactional
    public Optional<LoginHistoryDTO> recordLogin(Long accountId, String url) {
        return accountJpaRepository.findById(accountId).map(account -> {
            LoginHistory login = loginHistoryJpaRepository.saveAndFlush(new LoginHistory(account, url));
            // send event to Kafka after the transaction commits
            eventPublisher.publishEvent(new AccountLoginEvent(accountId, url));
            return new LoginHistoryDTO(login.getId(), login.getUrl(), login.getLoggedAt());
        });
    }
}
