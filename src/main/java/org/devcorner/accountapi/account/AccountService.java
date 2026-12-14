package org.devcorner.accountapi.account;

import org.devcorner.accountapi.account.dto.AccountDTO;
import org.devcorner.accountapi.account.dto.AccountPatchDTO;
import org.devcorner.accountapi.account.dto.AccountSummaryDTO;
import org.devcorner.accountapi.tables.count.TableCount;
import org.devcorner.accountapi.tables.count.TableCountJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AccountService {

    private final AccountJpaRepository accountJpaRepository;
    private final AccountMapper accountMapper;
    private final TableCountJpaRepository tableCountRepository;

    public AccountService(AccountJpaRepository accountJpaRepository,
                          AccountMapper accountMapper,
                          TableCountJpaRepository tableCountRepository) {
        this.accountJpaRepository = accountJpaRepository;
        this.accountMapper = accountMapper;
        this.tableCountRepository = tableCountRepository;
    }

    @Transactional(readOnly = true)
    public Page<AccountSummaryDTO> findAll(Pageable pageable) {
        List<AccountSummaryDTO> content = accountJpaRepository.findAllBy(pageable, AccountSummaryDTO.class);
        return PageableExecutionUtils.getPage(content, pageable, this::countAccounts);
    }

    @Transactional(readOnly = true)
    public Page<AccountDTO> findAllDetail(Pageable pageable) {
        List<AccountDTO> content = accountJpaRepository.findAllBy(pageable, Account.class).stream()
                .map(accountMapper::toDto)
                .toList();
        return PageableExecutionUtils.getPage(content, pageable, this::countAccounts);
    }

    /**
     * Total from the trigger-maintained tables_count; falls back to count(*) if the row is missing.
     */
    private long countAccounts() {
        return tableCountRepository.findById("accounts")
                .map(TableCount::getRowCount)
                .orElseGet(accountJpaRepository::count);
    }

    @Transactional(readOnly = true)
    public Optional<AccountDTO> findById(Long id) {
        return accountJpaRepository.findById(id).map(accountMapper::toDto);
    }

    public Account createAccount(Account account) {
        return accountJpaRepository.saveAndFlush(account);
    }

    public void deleteAccount(Long id) {
        if (!accountJpaRepository.existsById(id)) {
            throw new IllegalArgumentException("Account with ID " + id + " not found for deletion");
        }
        accountJpaRepository.deleteById(id);
    }

    /**
     * Applies only the non-null fields of {@code patch}; changes are flushed by dirty checking on commit.
     *
     * @return the patched account, or empty if no account has this id
     */
    @Transactional
    public Optional<Account> patchAccount(Long id, AccountPatchDTO patch) {
        return accountJpaRepository.findById(id).map(account -> {
            if (patch.name() != null && !patch.name().isBlank()) {
                account.setName(patch.name());
            }
            if (patch.email() != null && !patch.email().isBlank()) {
                account.setEmail(patch.email());
            }
            if (patch.role() != null && !patch.role().isBlank()) {
                account.setRole(patch.role());
            }
            return account;
        });
    }

    public void updateAccount(Long id, Account entity) {
        accountJpaRepository.save(accountJpaRepository.findById(id).map(existingAccount -> {
            existingAccount.setName(entity.getName());
            existingAccount.setEmail(entity.getEmail());
            existingAccount.setRole(entity.getRole());
            return existingAccount;
        }).orElseThrow(() -> new IllegalArgumentException("Account with ID " + id + " not found")));
    }
}
