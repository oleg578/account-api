package org.devcorner.accountapi.login;

import org.devcorner.accountapi.login.dto.LoginHistoryDTO;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface LoginHistoryJpaRepository extends JpaRepository<LoginHistory, Long> {

    List<LoginHistoryDTO> findByAccountIdOrderByLoggedAtDescIdDesc(Long accountId, Limit limit);

    /**
     * Logins after the given one in (loggedAt, id) descending order; id breaks ties of loggedAt.
     * The seemingly redundant {@code loggedAt <=} lets PostgreSQL seek in ix_login_history_account,
     * which it can't do with a plain OR.
     */
    @Query("""
            select new org.devcorner.accountapi.login.dto.LoginHistoryDTO(l.id, l.url, l.loggedAt)
            from LoginHistory l
            where l.account.id = :accountId
              and l.loggedAt <= :loggedAt
              and (l.loggedAt < :loggedAt or l.id < :id)
            order by l.loggedAt desc, l.id desc
            """)
    List<LoginHistoryDTO> findByAccountIdAfter(Long accountId, Instant loggedAt, Long id, Limit limit);
}
