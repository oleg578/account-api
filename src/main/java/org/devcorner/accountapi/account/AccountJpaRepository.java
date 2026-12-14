package org.devcorner.accountapi.account;

import org.devcorner.accountapi.account.dto.AccountSummaryDTO;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountJpaRepository extends JpaRepository<Account, Long> {

    /**
     * Page of accounts without a count query; {@code type} is the result type:
     * a DTO projection (e.g. {@link AccountSummaryDTO}) or {@link Account} itself.
     */
    <T> List<T> findAllBy(Pageable pageable, Class<T> type);
}
