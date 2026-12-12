# 02. 예외 / 응답 처리

> 관련 코드 : `config/exception/` (`ApiResponse`, `BizException`, `GlobalExceptionHandler`, `GlobalResponseHandler`)

<br>

## 1. 목표

- 컨트롤러는 **성공 응답만** 작성하고 try-catch 를 쓰지 않는다.
- 성공 / 실패 모두 **같은 형식(`ApiResponse`)** 으로 응답한다.
- 화면에 보여줄 문구는 **메시지 코드 → `tb_message`** 에서 조회한다.

| 클래스 | 역할 |
|---|---|
| `ApiResponse` | 성공 / 실패 응답을 담는 공통 객체 |
| `BizException` | 비즈니스 오류 (에러 코드를 담음) |
| `GlobalExceptionHandler` | **실패** 응답 생성 (400 / 500 메서드 분리) |
| `GlobalResponseHandler` | **성공** 응답의 메시지 코드를 문구로 변환 |

<br>

## 2. ApiResponse

```java
public class ApiResponse<T> {
    private String code;        // "SUCCESS" 또는 에러 코드
    private String message;     // 화면에 보여줄 문구
    private T data;             // 실제 데이터

    @JsonIgnore
    private String messageCode; // 성공 메시지 코드 (응답 JSON 에는 안 나감)

    success(data)                // 성공, 알림 없음
    success(data, messageCode)   // 성공, 메시지 코드 지정
    fail(code, message)          // 실패 (GlobalExceptionHandler 에서 사용)
}
```

응답 예시

```json
{ "code": "SUCCESS",  "message": "정상적으로 조회 하였습니다.", "data": [ ... ] }
{ "code": "CODE0008", "message": "이미 등록된 유저 입니다.",     "data": null }
```

- `@AllArgsConstructor` 를 쓰지 않음 → 필드가 늘면 생성자 인자가 바뀌어 오류가 나기 쉬움. static 메서드 + setter 로 생성
- `success` 를 두 개로 오버로딩 → 알림 유무를 호출하는 쪽에서 명확히 구분

<br>

## 3. BizException

```java
public class BizException extends RuntimeException {
    private final String errorCode;

    BizException(String errorCode)
    BizException(String errorCode, String message)
    BizException(String errorCode, String message, Throwable cause)   // 원인 예외 보존
}
```

- `RuntimeException` 상속 → try-catch / throws 강제 없음, 트랜잭션 롤백 대상
- 인자는 **문장이 아니라 코드** : `new BizException("CODE0008")`
  (문장을 넣으면 그 문장으로 `tb_message` 를 찾아서 "정의되지 않은 메세지 입니다." 가 나옴)

<br>

## 4. 두 Handler 는 어떻게 호출되는가

두 클래스 모두 **우리 코드가 직접 호출하지 않습니다.** 스프링이 정해진 시점에 호출합니다.

### ① 서버 기동 시 : 등록

```
@RestControllerAdvice 스캔
 ├─ GlobalExceptionHandler  : @ExceptionHandler 메서드 → "예외 처리 담당" 으로 등록
 │     BizException → handleBizException()   (400)
 │     Exception    → handleException()      (500)
 │
 └─ GlobalResponseHandler   : ResponseBodyAdvice 구현 → "응답 바디 가공 담당" 으로 등록
       응답이 JSON 으로 바뀌기 직전 beforeBodyWrite() 실행
```

### ② 성공할 때

```
브라우저 → DispatcherServlet → Controller → Service (정상 반환)
   ← return ResponseEntity.ok(ApiResponse.success(list, "CODE0009"))
        messageCode = "CODE0009", message = null

DispatcherServlet : 반환값을 JSON 으로 바꾸기 직전
   ↓
GlobalResponseHandler.beforeBodyWrite()          ← 스프링이 자동 호출
   messageCode 있음 + message 없음 → tb_message 조회 → message 채움
   ↓
Jackson 변환 (messageCode 는 @JsonIgnore)
   ↓
200 { code:"SUCCESS", message:"정상적으로 조회 하였습니다.", data:[...] }
```

### ③ 실패할 때

```
브라우저 → DispatcherServlet → Controller → Service : throw new BizException("CODE0008")
   ← 컨트롤러에 catch 없음 → 예외가 그대로 올라감

DispatcherServlet : 예외 도착 → 처리 담당 찾기 (ExceptionHandlerExceptionResolver)
   BizException        → handleBizException()   (400)
   그 외 모든 예외      → handleException()      (500)
   ↓
handleBizException(req, ex)                       ← 스프링이 자동 호출
   ex.getErrorCode() → tb_message 조회 → ApiResponse.fail(코드, 문구) → 400
   ↓
GlobalResponseHandler.beforeBodyWrite()           ← 실패 응답도 거침
   messageCode 없음 → 그대로 통과
   ↓
400 { code:"CODE0008", message:"이미 등록된 유저 입니다.", data:null }
```

**400 / 500 이 나뉘는 기준은 예외 타입**입니다. 스프링은 던져진 예외와 가장 가까운 타입의 `@ExceptionHandler` 를 고릅니다. (`BizException` 은 `Exception` 의 하위지만 전용 메서드가 있어 그쪽으로)

### 비교

| | GlobalResponseHandler | GlobalExceptionHandler |
|---|---|---|
| 표시 | `implements ResponseBodyAdvice` | `@ExceptionHandler(타입.class)` |
| 호출 시점 | 응답 바디가 JSON 이 되기 직전 (성공·실패 모두) | 컨트롤러 밖으로 예외가 나왔을 때만 |
| 하는 일 | messageCode → message | 예외 → 400 / 500 `ApiResponse.fail` |
| 동작 안 하는 경우 | 반환값이 `ApiResponse` 가 아님 | 컨트롤러가 try-catch 로 먼저 잡음 |

<br>

## 5. try-catch 사용 기준

### 컨트롤러에서 try-catch 를 쓰면 안 되는 이유

예외는 던져진 곳에서 호출한 쪽으로 **거꾸로 올라갑니다.** 중간에 누가 잡으면 거기서 멈춥니다.

```
경우 1. 컨트롤러에 try-catch 없음
  Service     : BizException 던짐
     ↑
  Controller  : catch 없음 → 위로 넘김
     ↑
  DispatcherServlet : 예외 도착 → handleBizException() 실행   ✅ 로그 / DB 문구 / 400

경우 2. 컨트롤러에 try-catch 있음
  Service     : BizException 던짐
     ↑
  Controller  : catch 로 잡고 badRequest 응답을 정상 return
     ↑
  DispatcherServlet : 정상 응답이네? 그대로 전달   ❌ 핸들러 호출 안 됨 (로그 없음, DB 문구 없음)
```

> 컨트롤러 직접 처리와 `GlobalExceptionHandler` 는 **둘 중 하나만** 써야 합니다. 같이 쓰면 컨트롤러가 먼저 잡습니다.

### 서비스에서 try-catch 를 쓰면 생기는 문제

```java
try {
    userRepository.save(userEntity);
} catch (Exception e) {
    System.out.println("저장 실패");   // 삼켜버림
}
```

- 트랜잭션 인터셉터는 메서드 **밖으로 예외가 나와야** 롤백 → 안에서 잡으면 커밋
- `GlobalExceptionHandler` 도 실행 안 됨 → 화면은 실패인데 200 성공

### 그래도 try-catch 가 필요한 경우

`GlobalExceptionHandler` 가 대신하는 건 **"오류 응답 보내기"** 뿐입니다. 그 자리에서만 할 수 있는 일이 있으면 잡습니다.

| 목적 | 예 | 잡은 뒤 |
|---|---|---|
| 의미 있는 예외로 바꾸기 | 결제 시간 초과 → `BizException("PAY00001")` | 다시 throw |
| 재시도 | 외부 API 일시 오류 → 3회 재호출 | 실패 시 throw |
| 대체 처리 | 추천 API 실패 → 기본 목록 | 정상 반환 |
| 일부 실패해도 계속 | 일괄 처리 중 1건 실패 → 기록 후 계속 | 계속 진행 |
| 자원 정리 | 스트림 닫기 | finally / try-with-resources |

```java
try {
    return paymentClient.charge(request);
} catch (PaymentTimeoutException e) {                          // 정체를 아는 예외만
    log.error("결제 시간 초과 - orderId={}", request.getOrderId(), e);
    throw new BizException("PAY00001", "결제 시간 초과", e);      // 다시 던짐 → 롤백 + 400
}
```

### 오류 종류별 처리

| 종류 | 예 | 처리 |
|---|---|---|
| 비즈니스 규칙 위반 | 중복 코드, 없는 데이터 | `if` 검사 → `throw new BizException("코드")` → 400 |
| 예상 가능한 기술 오류 | 외부 API 시간 초과, 동시 저장 중복 키 | **특정 예외만** catch → `BizException` 으로 다시 throw → 400 |
| 알 수 없는 오류 | DB 장애, NullPointerException | **아무것도 안 함** → `handleException` → 500 |

### 중복 체크는 예외가 아니다

`findMessageCodeDupCheck` 처럼 "있나요?" 를 묻는 API 는 **"있다"도 정상 결과**입니다.
→ `BizException` 이 아니라 `success(true/false, 결과별 코드)` 로 응답합니다.

예외로 처리하면 화면에서 "중복"과 "서버 오류"를 구분할 수 없고, 확인할 때마다 에러 로그가 쌓입니다.
예외가 맞는 건 **중복인데 저장을 시도**하는 경우입니다. (`saveMessage` / `saveUser` 의 `BizException`)

<br>

## 6. ResponseEntity

HTTP 응답 전체(상태 코드 + 헤더 + 바디)를 제어하는 스프링 클래스입니다.

| 객체 | 담는 것 | 누가 보나 |
|---|---|---|
| `ApiResponse` | 응답 **바디** (`code`, `message`, `data`) | 화면의 `result` |
| `ResponseEntity` | **HTTP 응답 전체** (상태 코드, 헤더, 바디) | 브라우저 (`response.ok`, `response.status`) |

- 성공 응답은 `@RestController` 가 객체만 반환해도 200 이라 `ResponseEntity` 가 필수는 아님 → **통일을 위해 사용**
- 실패 응답은 400 / 500 을 정해야 하므로 **반드시 필요**

```java
ResponseEntity.ok(apiResponse);                                           // 200
ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponse);          // 400
ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse); // 500
```

<br>

## 7. 계층별 역할

| 계층 | 다루는 것 |
|---|---|
| Controller | DTO 만 (요청 받기, `ApiResponse` 로 응답) |
| Service | 엔티티 ↔ DTO 변환, 비즈니스 규칙, 트랜잭션 |
| Repository | 엔티티만 |

엔티티를 그대로 응답하지 않는 이유

- DB 구조가 API 에 그대로 노출 (컬럼 변경 → 화면 영향)
- 노출하면 안 되는 값까지 나감 (예: password)
- 연관관계가 생기면 순환 참조 / 지연 로딩 오류
- 트랜잭션 밖에서 엔티티를 만지게 됨 (변환은 트랜잭션 안인 서비스에서)
