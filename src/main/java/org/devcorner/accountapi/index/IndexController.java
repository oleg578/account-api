package org.devcorner.accountapi.index;

import org.devcorner.accountapi.dto.CommonResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class IndexController {

    @GetMapping
    public ResponseEntity<CommonResponseDTO> index() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(new CommonResponseDTO(HttpStatus.OK.value(), "Account API V1.0"));
    }
}
