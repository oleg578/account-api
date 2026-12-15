package org.devcorner.accountapi.login;

import org.devcorner.accountapi.account.AccountJpaRepository;
import org.devcorner.accountapi.login.dto.LoginHistoryDTO;
import org.devcorner.accountapi.tables.count.TableCount;
import org.devcorner.accountapi.tables.count.TableCountJpaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class LoginHistoryService {

    private final LoginHistoryJpaRepository loginHistoryJpaRepository;
    private final AccountJpaRepository accountJpaRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TableCountJpaRepository tableCountRepository;

    public LoginHistoryService(LoginHistoryJpaRepository loginHistoryJpaRepository,
                               AccountJpaRepository accountJpaRepository,
                               ApplicationEventPublisher eventPublisher,
                               TableCountJpaRepository tableCountRepository) {
        this.loginHistoryJpaRepository = loginHistoryJpaRepository;
        this.accountJpaRepository = accountJpaRepository;
        this.eventPublisher = eventPublisher;
        this.tableCountRepository = tableCountRepository;
    }

    /**
     * @return the account's logins, or empty if no account has this id
     */
    @Transactional(readOnly = true)
    public Page<LoginHistoryDTO> findByAccountId(Long accountId, Pageable pageable) {
        List<LoginHistoryDTO> content = loginHistoryJpaRepository.findByAccountId(
                accountId, pageable, LoginHistoryDTO.class);
        return PageableExecutionUtils.getPage(content, pageable, this::countLoginHistory);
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

    /**
     * Total from the trigger-maintained tables_count; falls back to count(*) if the row is missing.
     */
    private long countLoginHistory() {
        return tableCountRepository.findById("login_history")
                .map(TableCount::getRowCount)
                .orElseGet(loginHistoryJpaRepository::count);
    }
}
