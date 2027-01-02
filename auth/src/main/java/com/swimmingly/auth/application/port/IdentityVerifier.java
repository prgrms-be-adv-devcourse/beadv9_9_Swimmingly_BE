package com.swimmingly.auth.application.port;

import com.swimmingly.auth.application.dto.VerifiedIdentity;

public interface IdentityVerifier {

	//  본인인증 결과 조회
	VerifiedIdentity verify(String receiptId);
}
