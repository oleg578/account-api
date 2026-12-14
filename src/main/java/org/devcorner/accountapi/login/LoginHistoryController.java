package org.devcorner.accountapi.login;

import jakarta.validation.Valid;
import org.devcorner.accountapi.dto.CommonResponseDTO;
import org.devcorner.accountapi.login.dto.LoginHistoryDTO;
import org.devcorner.accountapi.login.dto.LoginRequestDTO;
import org.devcorner.accountapi.dto.PageResponseDTO;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts/{accountId}/logins")
public class LoginHistoryController {

    private final LoginHistoryService loginHistoryService;

    public LoginHistoryController(LoginHistoryService loginHistoryService) {
        this.loginHistoryService = loginHistoryService;
    }

    @GetMapping
    PageResponseDTO<LoginHistoryDTO> listLogins(
            @PathVariable Long accountId,
            @SortDefault(sort = "loggedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponseDTO.from(loginHistoryService.findByAccountId(accountId, pageable));
    }

    @PostMapping
    ResponseEntity<?> recordLogin(
            @PathVariable Long accountId,
            @Valid @RequestBody LoginRequestDTO request,
            BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new CommonResponseDTO(
                            HttpStatus.BAD_REQUEST.value(),
                            "Validation error: " + fieldError.getField() + " - " + fieldError.getDefaultMessage()));
        }
        return loginHistoryService.recordLogin(accountId, request.url())
                .<ResponseEntity<?>>map(login -> ResponseEntity.status(HttpStatus.CREATED).body(login))
                .orElseGet(() -> accountNotFound(accountId));
    }

    private static ResponseEntity<CommonResponseDTO> accountNotFound(Long accountId) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new CommonResponseDTO(HttpStatus.NOT_FOUND.value(), "Account with ID " + accountId + " not found"));
    }
}
