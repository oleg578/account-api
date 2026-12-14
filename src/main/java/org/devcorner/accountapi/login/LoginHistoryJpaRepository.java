package org.devcorner.accountapi.login;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoginHistoryJpaRepository extends JpaRepository<LoginHistory, Long> {

    <T> List<T> findByAccountId(Long accountId, Pageable pageable, Class<T> type);
}
