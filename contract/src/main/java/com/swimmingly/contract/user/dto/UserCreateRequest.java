package com.swimmingly.contract.user.dto;

import java.time.Instant;
import java.time.LocalDate;

public record UserCreateRequest(
        String name,
        String phone,
        LocalDate birthDate,
        String nickname,
        String diHash,
        Instant termsAgreedAt
) {

}
