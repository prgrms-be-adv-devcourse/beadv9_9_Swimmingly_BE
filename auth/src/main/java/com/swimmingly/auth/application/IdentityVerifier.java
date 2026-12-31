package com.swimmingly.auth.application;

public interface IdentityVerifier {

    //  본인인증 결과 조회
    VerifiedIdentity verify(String receiptId);
}
