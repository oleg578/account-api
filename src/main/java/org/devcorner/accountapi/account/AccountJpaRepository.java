package org.devcorner.accountapi.account;

import org.devcorner.accountapi.account.dto.AccountDTO;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountJpaRepository extends JpaRepository<Account, Long> {

    List<AccountDTO> findAllByOrderByIdAsc(Limit limit);

    List<AccountDTO> findByIdGreaterThanOrderByIdAsc(Long id, Limit limit);
}
