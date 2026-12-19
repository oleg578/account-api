package org.devcorner.accountapi.pagination;

import org.devcorner.accountapi.dto.CommonResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class PaginationExceptionHandler {

    @ExceptionHandler(InvalidCursorException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    CommonResponseDTO invalidCursor(InvalidCursorException e) {
        return new CommonResponseDTO(HttpStatus.BAD_REQUEST.value(), e.getMessage());
    }

    // Raised for constraints on request parameters, e.g. @Min/@Max on size.
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    CommonResponseDTO invalidParameter(HandlerMethodValidationException e) {
        var result = e.getParameterValidationResults().getFirst();
        return new CommonResponseDTO(HttpStatus.BAD_REQUEST.value(),
                "Validation error: " + result.getMethodParameter().getParameterName() + " - "
                        + result.getResolvableErrors().getFirst().getDefaultMessage());
    }
}
