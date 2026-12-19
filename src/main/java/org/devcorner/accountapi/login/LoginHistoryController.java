package org.devcorner.accountapi.login;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.devcorner.accountapi.dto.CommonResponseDTO;
import org.devcorner.accountapi.dto.CursorPageDTO;
import org.devcorner.accountapi.login.dto.LoginHistoryDTO;
import org.devcorner.accountapi.login.dto.LoginRequestDTO;
import org.devcorner.accountapi.pagination.PageSize;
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
    CursorPageDTO<LoginHistoryDTO> listLogins(
            @PathVariable Long accountId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = PageSize.DEFAULT) @Min(1) @Max(PageSize.MAX) int size) {
        return loginHistoryService.findByAccountId(accountId, cursor, size);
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
