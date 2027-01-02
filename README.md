# 일사천리 BE

창작자 마켓 서비스 **일사천리**의 백엔드 저장소입니다.

- 브랜치, 커밋, PR 규칙: [CONTRIBUTING.md](CONTRIBUTING.md)
- 작업 티켓: [Jira MAD](https://madeby.atlassian.net/jira/software/projects/MAD/summary)

**기술 스택:** Java 21, Spring Boot 4.2.1, Gradle, PostgreSQL 17

## 환경 변수 설정하기

처음 한 번은 환경 변수를 설정합니다. `.env`는 Git에 올라가지 않습니다.

1. 최상위 폴더의 `.env.example`을 복사해 `.env`를 만듭니다.
2. 아래 명령을 터미널에서 실행하면 임의의 문자열이 나옵니다.

Windows (PowerShell)

```powershell
[guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
```

Mac (터미널)

```bash
openssl rand -hex 32
```

3. 나온 문자열을 복사해 `.env`의 `JWT_SECRET_KEY=` 뒤에 공백 없이 붙여넣습니다. 만든 값은 공유하거나 커밋하지 않습니다.


## 처음 실행하기

Java 21과 Docker가 필요합니다. Gradle은 따로 설치하지 않아도 됩니다.
명령은 모두 저장소의 최상위 폴더에서 실행합니다. Windows 명령 프롬프트에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다.

```bash
docker compose up -d      # 1. 로컬 DB 실행
./gradlew :app:bootRun    # 2. 애플리케이션 실행 (종료: Ctrl + C)
```

로그에 `Started SwimminglyApplication`이 나오면 성공입니다. 주소는 `http://localhost:8080`입니다.

IntelliJ에서는 `app`이나 `user` 같은 하위 폴더가 아니라 **최상위 폴더**를 엽니다. `app` 모듈의 `SwimminglyApplication` 실행 구성에 환경 변수 `SPRING_PROFILES_ACTIVE=local`을 추가하고 실행합니다. `bootRun`은 `local` 프로파일을 자동으로 사용합니다.

## 멀티 모듈 이해하기

보통의 Spring 프로젝트는 `src` 폴더 하나에 모든 코드를 넣습니다. 이 프로젝트는 회원, 상품, 주문 같은 도메인마다 폴더를 나누고, 폴더마다 `src`와 `build.gradle`을 따로 둡니다. 이 폴더 하나하나가 **모듈**입니다.

- 모듈은 나뉘어 있어도 **서버는 하나**입니다. `app`이 모든 모듈을 모아 함께 실행합니다.
- 모듈끼리는 `contract`의 **인터페이스로 메서드를 호출**하거나 이벤트를 주고받습니다. HTTP로 통신하지 않습니다.
- 도메인 모듈은 `common`과 `contract`에만 의존할 수 있습니다. 다른 도메인 모듈을 `build.gradle`에 추가하면 **빌드가 실패**합니다.

```mermaid
flowchart LR
    app["app (실행)"] --> domain["도메인 모듈 7개"]
    domain --> common["common (공통)"]
    domain --> contract["contract (모듈 간 계약)"]
```

화살표는 "가져다 쓴다"는 뜻이고, 반대 방향으로는 쓸 수 없습니다.

### 어떤 코드를 어디에 두나요?

| 모듈 | 넣는 코드 |
| --- | --- |
| `user` | 회원 |
| `product` | 상품 |
| `auction` | 경매 |
| `drop` | 드롭 |
| `order` | 주문 |
| `payment` | 결제 |
| `settlement` | 정산 |
| `common` | 여러 도메인이 함께 쓰는 코드 (공통 예외, 공통 응답 등) |
| `contract` | 모듈끼리 주고받는 인터페이스, DTO, 이벤트 타입 |
| `app` | 실행 클래스와 `application.yml`. 도메인 기능은 넣지 않습니다. |

한 도메인에서만 쓰는 코드는 `common`이 아니라 그 도메인 모듈에 둡니다.

### 모듈 안의 구조

```
product/
├── build.gradle                          이 모듈이 쓰는 다른 모듈과 라이브러리
└── src/
    ├── main/java/com/swimmingly/product/     기능 코드
    └── test/java/com/swimmingly/product/     테스트 코드
```

패키지는 반드시 `com.swimmingly.<모듈명>`으로 시작해야 합니다. 다른 이름을 쓰면 Spring이 클래스를 찾지 못합니다.

## 따라 하기: 기능 추가

상품 이름을 돌려주는 API를 `product` 모듈에 만드는 예시입니다. 컨트롤러와 서비스를 만드는 방법은 일반 Spring 프로젝트와 같습니다.

**1. 서비스를 만듭니다.**

```java
// product/src/main/java/com/swimmingly/product/ProductService.java
package com.swimmingly.product;

import org.springframework.stereotype.Service;

@Service
public class ProductService {

	public String getName(Long productId) {
		return "상품 " + productId;
	}
}
```

**2. 컨트롤러를 만듭니다.**

```java
// product/src/main/java/com/swimmingly/product/ProductController.java
package com.swimmingly.product;

import com.swimmingly.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@GetMapping("/api/v1/products/{productId}")
	public ApiResponse<String> getProduct(@PathVariable Long productId) {
		return ApiResponse.success(productService.getName(productId));
	}
}
```

**3. 애플리케이션을 다시 실행하고 호출합니다.** `app`에 따로 등록할 것은 없습니다.

회원가입, 로그인, 상품·경매 조회, Swagger를 제외한 API는 로그인이 필요합니다. 상품·경매 조회는 바로 호출할 수 있습니다.

로그인이 필요한 API는 로그인 API(`POST /api/v1/auth/login`)로 받은 `accessToken`을 헤더에 넣습니다.

```bash
curl -H "Authorization: Bearer 발급받은_토큰" http://localhost:8080/api/v1/products/1
```

## 공통 응답과 예외 처리

모든 API는 같은 형식으로 응답합니다. **성공하면 `ApiResponse`를 반환하고, 실패하면 예외를 던집니다.** 실패 응답은 `common`의 `ExceptionAdvice`가 만들어 주므로 컨트롤러에서 `try-catch`를 쓰지 않습니다.

### 성공 응답

```java
// 200 OK
@GetMapping("/api/v1/orders/{orderId}")
public ApiResponse<OrderResponse> getOrder(@PathVariable Long orderId) {
	return ApiResponse.success(orderService.getOrder(orderId));
}

// 201 Created: HTTP 상태도 바꿔야 하므로 ResponseEntity로 감쌉니다.
@PostMapping("/api/v1/orders")
public ResponseEntity<ApiResponse<OrderResponse>> createOrder(@Valid @RequestBody OrderRequest request) {
	return ResponseEntity.status(SuccessStatus.CREATED.getHttpStatus())
		.body(ApiResponse.success(SuccessStatus.CREATED, orderService.create(request)));
}
```

```json
{
  "success": true,
  "code": "OK",
  "message": "요청이 성공했습니다.",
  "data": { "orderId": 1024 }
}
```

돌려줄 데이터가 없으면 `ApiResponse.success(null)`을 반환합니다. 이때 `data`는 응답에서 빠집니다.

### 실패 응답

**1. 도메인 모듈에 에러 코드를 추가합니다.** 파일이 없으면 `product`의 `ProductErrorStatus`를 참고해 `도메인명ErrorStatus`를 만듭니다. 코드는 `도메인-번호` 형식입니다.

```java
// product/src/main/java/com/swimmingly/product/ProductErrorStatus.java
OUT_OF_STOCK(HttpStatus.CONFLICT, "PRODUCT-001", "재고가 부족합니다.");
```

**2. 서비스에서 예외를 던집니다.**

```java
throw new GeneralException(ProductErrorStatus.OUT_OF_STOCK);
```

에러 코드에 적은 HTTP 상태(409)로 아래 응답이 나갑니다.

```json
{
  "success": false,
  "code": "PRODUCT-001",
  "message": "재고가 부족합니다."
}
```

여러 도메인이 함께 쓰는 에러는 `common`의 `ErrorStatus`에 있습니다. 예: `ErrorStatus.NOT_FOUND`

### 입력값 검증

요청 객체에 제약을 붙이고, 컨트롤러 파라미터에 `@Valid`를 붙입니다. `message`에 적은 문구가 응답의 `reason`이 됩니다.

```java
public record OrderRequest(
	@Min(value = 1, message = "1 이상이어야 합니다.") int quantity
) {
}
```

```json
{
  "success": false,
  "code": "COMMON-001",
  "message": "입력값이 올바르지 않습니다.",
  "errors": [
    { "field": "quantity", "reason": "1 이상이어야 합니다." }
  ]
}
```

JSON 문법이나 타입이 잘못된 요청은 필드를 특정할 수 없어 `errors` 없이 나갑니다.

### 주의할 점

- `ApiResponse`는 `com.swimmingly.common.response.ApiResponse`를 import합니다. Swagger에도 이름이 같은 어노테이션이 있습니다.
- 로그인하지 않았으면 401 `COMMON-002`, 권한이 없으면 403 `COMMON-003`을 같은 형식으로 응답합니다.

## API 명세 (Swagger)

애플리케이션을 실행하고 `http://localhost:8080/swagger-ui.html`에 접속합니다. 

로그인이 필요한 API는 로그인 API로 받은 `accessToken`을 오른쪽 위 **Authorize**에 입력한 뒤 호출합니다. `Bearer`는 자동으로 붙으므로 토큰만 넣습니다.

컨트롤러는 자동으로 명세에 추가됩니다. 설명을 더하려면 컨트롤러에 `@Tag`, 메서드에 `@Operation`을 붙입니다.

## 따라 하기: 다른 모듈의 코드 사용

도메인 모듈끼리는 직접 의존하지 않고 `contract`의 인터페이스로 연결합니다. `order`에서 `product`의 상품 이름을 조회하는 예시입니다.

**1. `contract`에 인터페이스를 만듭니다.** 데이터를 가진 도메인의 이름으로 패키지를 나눕니다.

```java
// contract/src/main/java/com/swimmingly/contract/product/ProductFacade.java
package com.swimmingly.contract.product;

public interface ProductFacade {

	String getName(Long productId);
}
```

**2. 데이터를 가진 모듈에서 구현합니다.** 위에서 만든 `ProductService`가 구현하도록 바꿉니다.

```java
// product/src/main/java/com/swimmingly/product/ProductService.java
package com.swimmingly.product;

import com.swimmingly.contract.product.ProductFacade;
import org.springframework.stereotype.Service;

@Service
public class ProductService implements ProductFacade {

	@Override
	public String getName(Long productId) {
		return "상품 " + productId;
	}
}
```

**3. 사용하는 모듈에서 인터페이스를 주입받습니다.** 실행할 때 Spring이 구현체를 연결합니다.

```java
// order/src/main/java/com/swimmingly/order/OrderService.java
package com.swimmingly.order;

import com.swimmingly.contract.product.ProductFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderService {

	private final ProductFacade productFacade;

	public String order(Long productId) {
		return productFacade.getName(productId) + " 주문 완료";
	}
}
```

지켜야 할 점은 두 가지입니다.

- **다른 도메인 모듈을 `build.gradle`에 추가하지 않습니다.** 도메인 모듈은 `common`과 `contract`에만 의존할 수 있고, `implementation project(':product')`처럼 추가하면 빌드가 실패합니다.
- **`contract`에는 인터페이스, DTO, 이벤트 타입만 둡니다.** 엔티티, Repository, 구현 코드는 넣지 않습니다. 그래야 한 도메인의 테이블이 바뀌어도 다른 도메인에 영향이 적습니다.

## 라이브러리 추가

| 사용하는 곳 | 선언할 파일 |
| --- | --- |
| 모든 모듈 | 최상위 `build.gradle`의 `subprojects` 안 |
| 한 모듈 | 그 모듈의 `build.gradle` |

Web, JPA, Validation, Security, AOP, Swagger(springdoc), Lombok과 테스트 라이브러리는 `contract`를 제외한 모든 모듈에 이미 들어 있습니다.
Spring Boot가 관리하는 라이브러리는 버전을 적지 않습니다.

## 데이터베이스

- 로컬 DB는 `localhost:5433`이며 DB 이름, 사용자, 비밀번호는 모두 `swimmingly`입니다.
- 로컬 접속 정보는 `application-local.yml`에 있고 `local` 프로파일에서만 사용합니다. 로컬에서 다른 DB를 쓰려면 환경 변수 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`를 지정합니다.
- `local` 프로파일이 아니면 세 환경 변수가 모두 필요합니다. 하나라도 없으면 실행에 실패합니다.
- **엔티티를 만들어도 테이블은 자동으로 생기지 않습니다.** 테이블을 소유한 모듈의 `src/main/resources/db/migration/<모듈명>/`에 Flyway SQL을 함께 추가합니다. 예: `user/src/main/resources/db/migration/user/V202612281000__create_users.sql` (버전은 `연월일시분`이며 모든 모듈에서 겹치면 안 됩니다)
- 앱을 실행하면 Flyway가 SQL을 적용한 뒤 Hibernate가 엔티티와 테이블을 대조합니다(`ddl-auto: validate`). 테이블이나 컬럼이 없거나 타입이 다르면 앱이 뜨지 않습니다.
- `user`와 `order`는 SQL 예약어입니다. 엔티티에 `@Table(name = "users")`, `@Table(name = "orders")`처럼 이름을 지정합니다.

```bash
docker compose down       # DB 종료 (데이터 유지)
docker compose down -v    # DB 종료, 로컬 데이터도 모두 삭제
```

## 테스트

```bash
./gradlew :product:test   # 한 모듈만 테스트
./gradlew build           # 전체 빌드와 테스트 (PR을 올리기 전에 실행, Docker 필요)
```

| 테스트 위치 | 사용하는 DB |
| --- | --- |
| 도메인 모듈 | H2. 메모리 DB라 Docker가 필요 없습니다. |
| `app` | PostgreSQL. 테스트할 때 Docker로 자동 실행됩니다. |

도메인 모듈에서도 `@DataJpaTest`와 `@WebMvcTest`를 쓸 수 있습니다. 필요한 설정은 `common`의 `ModuleTestApplication`에 있습니다.
PostgreSQL에서만 동작하는 쿼리는 H2에서 실패할 수 있으니 `app`에서 테스트합니다.

## 자주 만나는 문제

| 증상 | 확인할 것 |
| --- | --- |
| 다른 모듈의 클래스를 import할 수 없음 | 도메인 모듈끼리는 직접 쓸 수 없습니다. `contract`에 인터페이스가 있는지 확인합니다. |
| `모듈 경계 위반` 오류로 빌드 실패 | 오류에 나온 의존성을 `build.gradle`에서 제거하고 `contract`로 연동합니다. |
| API가 404 | 패키지가 `com.swimmingly.<모듈명>`으로 시작하는지 확인합니다. |
| API가 401 | 토큰이 없거나 만료되었습니다(유효기간 30분). 다시 로그인해 새 토큰을 사용합니다. |
| 실행할 때 DB 연결 실패 | IntelliJ라면 실행 구성에 `SPRING_PROFILES_ACTIVE=local`이 있는지, Docker가 켜져 있는지, `docker compose up -d`를 실행했는지 확인합니다. |
| `app` 테스트만 실패 | Docker가 켜져 있는지 확인합니다. |
| 실행할 때 `JWT_SECRET_KEY` 오류 | 최상위 폴더에 `.env`가 있고 값이 들어 있는지 확인합니다. |

## 새 도메인 모듈 추가

1. `settings.gradle`에 `include '모듈명'`을 추가합니다.
2. `모듈명/build.gradle`을 만들고 다른 도메인 모듈의 내용을 복사합니다.
3. `모듈명/src/main/java/com/swimmingly/모듈명/` 아래에 코드를 작성합니다.
4. `app/build.gradle`에 `implementation project(':모듈명')`을 추가합니다. 빠뜨리면 실행할 때 포함되지 않습니다.
