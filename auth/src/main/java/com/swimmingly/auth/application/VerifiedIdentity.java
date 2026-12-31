package com.swimmingly.auth.application;

import java.time.LocalDate;

// 본인인증으로 확인된 회원 정보
public record VerifiedIdentity(
        String name,
        String phone,
        LocalDate birthDate,
        String diHash
) {

}
