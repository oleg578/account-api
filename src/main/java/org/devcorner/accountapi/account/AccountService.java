package org.devcorner.accountapi.account;

import org.devcorner.accountapi.account.dto.AccountDTO;
import org.devcorner.accountapi.account.dto.AccountPatchDTO;
import org.devcorner.accountapi.account.dto.AccountSummaryDTO;
import org.devcorner.accountapi.dto.CursorPageDTO;
import org.devcorner.accountapi.pagination.CursorCodec;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AccountService {

    private final AccountJpaRepository accountJpaRepository;
    private final AccountMapper accountMapper;

    public AccountService(AccountJpaRepository accountJpaRepository,
                          AccountMapper accountMapper) {
        this.accountJpaRepository = accountJpaRepository;
        this.accountMapper = accountMapper;
    }

    /**
     * @param cursor {@code nextCursor} of the previous page, or {@code null} for the first page
     */
    @Transactional(readOnly = true)
    public CursorPageDTO<AccountSummaryDTO> findAll(String cursor, int size) {
        // the id is fetched only to build the cursor
        return findAllDetail(cursor, size).map(accountMapper::toSummaryDto);
    }

    /**
     * @param cursor {@code nextCursor} of the previous page, or {@code null} for the first page
     */
    @Transactional(readOnly = true)
    public CursorPageDTO<AccountDTO> findAllDetail(String cursor, int size) {
        Limit limit = Limit.of(size + 1);
        List<AccountDTO> rows = cursor == null
                ? accountJpaRepository.findAllByOrderByIdAsc(limit)
                : accountJpaRepository.findByIdGreaterThanOrderByIdAsc(CursorCodec.decode(cursor, 1)[0], limit);
        return CursorPageDTO.of(rows, size, account -> CursorCodec.encode(account.id()));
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
