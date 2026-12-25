# 일사천리 BE

창작자 마켓 서비스 **일사천리**의 백엔드 저장소입니다.

- 브랜치, 커밋, PR 규칙: [CONTRIBUTING.md](CONTRIBUTING.md)
- 작업 티켓: [Jira KAN](https://madeby.atlassian.net/jira/software/projects/KAN/summary)

## 기술 스택

Java 21, Spring Boot 4.2.1, Gradle, PostgreSQL 17

## 모듈 구조

Gradle 멀티 모듈로 나눈 모듈러 모놀리스입니다. 배포 결과물은 `app`의 jar 하나입니다.

| 모듈 | 역할 |
| --- | --- |
| `app` | 애플리케이션 실행, 환경 설정, 전체 모듈 조립 |
| `common` | 여러 도메인이 함께 쓰는 공통 코드 |
| `user` | 회원 |
| `auction` | 경매 |
| `drop` | 드롭 |
| `product` | 상품 |
| `order` | 주문 |
| `payment` | 결제 |
| `settlement` | 정산 |

- 각 모듈의 코드는 `com.swimmingly.<모듈명>` 패키지에 둡니다.
- 다른 도메인이 필요하면 해당 모듈의 `build.gradle`에 의존성을 선언합니다. 순환 의존은 빌드가 실패합니다.
- `common`은 도메인 모듈에 의존하지 않습니다.

## 실행 방법

Java 21과 Docker가 필요합니다.

```bash
docker compose up -d          # 로컬 DB 실행 (포트 5433)
./gradlew :app:bootRun        # 애플리케이션 실행
./gradlew build               # 전체 빌드와 테스트 (Docker 실행 필요)
```

DB 접속 정보는 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 환경 변수로 바꿀 수 있습니다.
