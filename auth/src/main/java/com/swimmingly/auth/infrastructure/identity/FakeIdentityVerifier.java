package com.swimmingly.auth.infrastructure.identity;

import com.swimmingly.auth.application.IdentityVerifier;
import com.swimmingly.auth.application.VerifiedIdentity;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;

// Bootpay 외부 API 연동 전까지 사용할 임시 구현입니다
@Component
@Profile("!prod")
public class FakeIdentityVerifier implements IdentityVerifier {

    @Override
    public VerifiedIdentity verify(String receiptId){

        // receiptId를 받으면 본인인증을 통과한 것처럼 회원 정보 돌려줌 (임시용)
        return new VerifiedIdentity(
                "홍길동",
                "01012345678",
                LocalDate.of(2000, 1, 1),
                sha256(receiptId));     // receiptId에 따라 값 달라짐
    }

    private String sha256(String value){
        try{
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        }catch (NoSuchAlgorithmException e){
            throw new IllegalStateException(e);
        }
    }
}
