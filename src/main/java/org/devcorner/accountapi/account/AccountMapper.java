package org.devcorner.accountapi.account;

import org.devcorner.accountapi.account.dto.AccountDTO;
import org.devcorner.accountapi.account.dto.AccountSummaryDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountMapper {

    AccountDTO toDto(Account account);

    AccountSummaryDTO toSummaryDto(AccountDTO account);

    @Mapping(target = "role", defaultValue = "GUEST")
    @Mapping(target = "id", ignore = true)
    Account toEntity(AccountDTO accountDto);
}
