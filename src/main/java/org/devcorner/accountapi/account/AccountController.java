package org.devcorner.accountapi.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.devcorner.accountapi.account.dto.AccountDTO;
import org.devcorner.accountapi.account.dto.AccountPatchDTO;
import org.devcorner.accountapi.account.dto.AccountSummaryDTO;
import org.devcorner.accountapi.dto.*;
import org.devcorner.accountapi.pagination.PageSize;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountMapper accountMapper;

    public AccountController(AccountService accountService, AccountMapper accountMapper) {
        this.accountService = accountService;
        this.accountMapper = accountMapper;
    }

    @GetMapping
    CursorPageDTO<AccountSummaryDTO> listAccounts(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = PageSize.DEFAULT) @Min(1) @Max(PageSize.MAX) int size) {
        return accountService.findAll(cursor, size);
    }

    @GetMapping("/detail")
    CursorPageDTO<AccountDTO> listAccountsDetail(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = PageSize.DEFAULT) @Min(1) @Max(PageSize.MAX) int size) {
        return accountService.findAllDetail(cursor, size);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> getAccount(@PathVariable Long id) {
        return accountService.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new CommonResponseDTO(HttpStatus.NOT_FOUND.value(), "Account with ID " + id + " not found")));
    }

    @PostMapping
    ResponseEntity<?> createAccount(@RequestBody AccountDTO account) {
        // create the account
        Account accountCreated = accountService.createAccount(accountMapper.toEntity(account));
        // return success response
        return ResponseEntity.status(HttpStatus.OK)
                .body(new CommonResponseDTO(
                        HttpStatus.OK.value(),
                        "Account id: " + accountCreated.getId() + " has been created"));
    }

    @PutMapping("/{id}")
    ResponseEntity<?> updateAccount(
            @PathVariable Long id,
            @Valid @RequestBody AccountDTO account,
            BindingResult bindingResult) {
        // check for validation errors
        if (bindingResult.hasErrors()) {
            FieldError fieldError = bindingResult.getFieldError();
            assert fieldError != null;
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new CommonResponseDTO(
                            HttpStatus.BAD_REQUEST.value(),
                            "Validation error: " +
                                    fieldError.getField() + " - " +
                                    fieldError.getDefaultMessage()));
        }
        // update the account
        try {
            accountService.updateAccount(id, accountMapper.toEntity(account));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new CommonResponseDTO(
                            HttpStatus.NOT_FOUND.value(),
                            e.getMessage()));
        }
        // return success response
        return ResponseEntity.status(HttpStatus.OK)
                .body(new CommonResponseDTO(
                        HttpStatus.OK.value(),
                        "Account id: " + id + " has been updated"));
    }

    @PatchMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, "application/merge-patch+json"})
    ResponseEntity<CommonResponseDTO> patchAccount(
            @PathVariable Long id,
            @Valid @RequestBody AccountPatchDTO patch,
            BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new CommonResponseDTO(
                            HttpStatus.BAD_REQUEST.value(),
                            "Validation error: " + fieldError.getField() + " - " + fieldError.getDefaultMessage()));
        }
        return accountService.patchAccount(id, patch)
                .map(_ -> ResponseEntity.ok(new CommonResponseDTO(
                        HttpStatus.OK.value(),
                        "Account id: " + id + " has been patched")))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new CommonResponseDTO(
                                HttpStatus.NOT_FOUND.value(),
                                "Account with ID " + id + " not found")));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<CommonResponseDTO> deleteAccount(@PathVariable Long id) {
        // delete the account
        try {
            accountService.deleteAccount(id);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new CommonResponseDTO(
                            HttpStatus.NOT_FOUND.value(),
                            e.getMessage()));
        }
        // return success response
        return ResponseEntity.status(HttpStatus.OK)
                .body(new CommonResponseDTO(
                        HttpStatus.OK.value(),
                        "Account id: " + id + " has been deleted"));
    }
}
