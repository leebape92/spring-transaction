# spring-transaction

스프링 **트랜잭션(AOP)** 과 **공통 응답 / 예외 / 메시지 처리 표준**을 직접 만들어 보며 정리한 학습 프로젝트입니다.

- 메서드 **이름 패턴**만으로 트랜잭션(읽기 전용 / 쓰기)을 적용하고, readOnly 트랜잭션에서 저장하면 어떻게 되는지 확인합니다.
- 컨트롤러에서 try-catch 없이 **성공은 `GlobalResponseHandler`, 실패는 `GlobalExceptionHandler`** 가 공통으로 응답을 만듭니다.
- 화면에 보여줄 문구는 **DB(`tb_message`)의 메시지 코드**로 관리하고, 프론트는 서버가 보낸 문구를 보여주기만 합니다.

<br>

## 목차

1. [기술 스택](#기술-스택)
2. [실행 방법](#실행-방법)
3. [화면](#화면)
4. [프로젝트 구조](#프로젝트-구조)
5. [핵심 설계 요약](#핵심-설계-요약)
6. [API 목록](#api-목록)
7. [메시지 코드](#메시지-코드)
8. [개발 표준](#개발-표준)
9. [남은 작업](#남은-작업)
10. [상세 문서](#상세-문서)

<br>

## 기술 스택

| 구분 | 사용 기술 |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5.6 (Web, Data JPA, Thymeleaf) |
| AOP / Transaction | Spring AOP (`AspectJExpressionPointcut`), `TransactionInterceptor` |
| DB | MySQL 8 |
| Build | Gradle |
| Front | Thymeleaf, jQuery 3.6, Fetch API (`async/await`) |
| 기타 | Lombok |

<br>

## 실행 방법

### 1. DB 준비

로컬 MySQL 에 스키마를 만듭니다. (접속 정보는 `src/main/resources/application-local.yml`)

```sql
CREATE DATABASE tx DEFAULT CHARACTER SET utf8mb4;
```

테이블은 JPA `ddl-auto: update` 로 서버 기동 시 자동 생성됩니다.

### 2. 서버 실행

```bash
./gradlew bootRun
```

STS / IntelliJ 에서는 `SpringTransactionApplication` 실행. 기본 프로파일은 `local` 입니다. (`application.yml`)

### 3. 초기 데이터

`local` 프로파일로 기동하면 `InitDataRunner` 가 기본 데이터를 넣습니다. 이미 있으면 건너뛰므로 재시작해도 중복되지 않습니다.

- 메시지 코드 : `CODE0001` ~ `CODE0009` ([메시지 코드](#메시지-코드) 참고)
- 유저 : `user1`, `user2` (tb_user 가 비어 있을 때만)

### 4. 접속

| 주소 | 화면 |
|---|---|
| http://localhost:8080/ | 대시보드 |
| http://localhost:8080/user | 유저 관리 (트랜잭션 / 예외 실습) |
| http://localhost:8080/message | 메시지 관리 |

<br>

## 화면

| 화면 | 기능 |
|---|---|
| **대시보드** (`home.html`) | 메뉴 바로가기, 응답 처리 표준 요약 |
| **유저 관리** (`user.html`) | 유저 조회(정상 / 400 / 500 실습), 유저 저장 |
| **메시지 관리** (`message.html`) | 메시지 조회, 신규 / 수정, 코드 중복 확인, 삭제(사용여부 N) |

공통 상단 메뉴는 `templates/fragments/header.html` 하나를 모든 화면이 `th:replace` 로 불러 씁니다.

<br>

## 프로젝트 구조

```
src/main/java/com/example/demo
├── PageController.java              # 화면 이동 (/, /user, /message)
├── config
│   ├── InitDataRunner.java          # local 기동 시 초기 데이터
│   ├── transaction
│   │   └── TransactionConfig.java   # 메서드 이름 패턴 기반 트랜잭션 AOP
│   └── exception
│       ├── ApiResponse.java         # 공통 응답 객체 { code, message, data }
│       ├── BizException.java        # 비즈니스 예외 (에러 코드)
│       ├── GlobalExceptionHandler.java   # 실패 응답 (400 / 500)
│       └── GlobalResponseHandler.java    # 성공 응답 (메시지 코드 → 문구)
├── user
│   ├── controller / service / repository / entity / dto
├── message
│   ├── controller / service / repository / entity / dto
└── util
    └── CommonUtils.java

src/main/resources
├── application.yml / application-{local,dev,prod}.yml
├── static
│   ├── css/common.css               # 공통 스타일
│   └── js/common.js                 # 공통 AJAX (ajaxRequest), 메시지 함수
└── templates
    ├── fragments/header.html        # 공통 상단 메뉴
    ├── home.html                    # 대시보드
    ├── user.html                    # 유저 관리
    └── message.html                 # 메시지 관리
```

<br>

## 핵심 설계 요약

### 1. 트랜잭션 : 메서드 이름으로 결정

`TransactionConfig` 가 `com.example.demo..service..*` 의 모든 메서드에 트랜잭션을 겁니다. 서비스에 `@Transactional` 을 붙이지 않습니다.

| 메서드 이름 | 트랜잭션 |
|---|---|
| `get*`, `find*`, `select*` | 읽기 전용 (readOnly) |
| `save*`, `update*`, `delete*`, 그 외 모두(`*`) | 쓰기 (모든 Exception 에서 롤백) |

> **실습 포인트** : `UserService.findUserList500()` 은 이름이 `find` 로 시작해 readOnly 인데 내부에서 `save()` 를 호출합니다.
> → MySQL 이 `Connection is read-only` 로 INSERT 를 거부 → 롤백 → 500 응답

자세한 내용 : [docs/01-transaction.md](docs/01-transaction.md)

### 2. 응답 / 예외 : 컨트롤러는 성공만 작성

```
[성공]  컨트롤러 ApiResponse.success(data, "CODE0009")
          → GlobalResponseHandler 가 CODE0009 → "정상적으로 조회 하였습니다." 로 변환 → 200

[400]   서비스 throw new BizException("CODE0008")
          → GlobalExceptionHandler.handleBizException → tb_message 문구 → 400

[500]   예상 못한 예외 (DB 오류, NullPointerException ...)
          → GlobalExceptionHandler.handleException → 공통 오류 문구 → 500
```

모든 응답 형식은 동일합니다.

```json
{ "code": "SUCCESS", "message": "정상적으로 조회 하였습니다.", "data": [ ... ] }
```

자세한 내용 : [docs/02-exception-response.md](docs/02-exception-response.md)

### 3. 프론트 : 호출 방식 하나, 문구는 서버가

```javascript
try {
    const result = await ajaxRequest("/message/findMessageList", { method: "GET", data: searchDatas });
    const list = result.data;      // 실제 데이터
} catch (err) {
    // 실패 문구는 ajaxRequest 가 이미 alert
}
```

- 서버가 `message` 를 보내면 성공 / 실패 상관없이 `ajaxRequest` 가 alert
- 저장 · 삭제 후 목록 새로고침처럼 성공 alert 가 필요 없으면 `silent: true`
- 화면에서 직접 쓰는 문구는 **서버 요청 전 입력 체크**뿐

자세한 내용 : [docs/03-frontend-message.md](docs/03-frontend-message.md)

<br>

## API 목록

모든 API 는 `ApiResponse` 로 응답합니다. (예외 : `/user/saveUser` — [남은 작업](#남은-작업) 참고)

### 유저 `/user`

| Method | URL | 설명 | 성공 메시지 |
|---|---|---|---|
| POST | `/user/findUserList` | 유저 목록 조회 (0건이면 400 `TEST0001`) | CODE0009 |
| POST | `/user/findUserList400` | **실습** : 데이터가 있으면 강제로 BizException → 400 | - |
| POST | `/user/findUserList500` | **실습** : readOnly 트랜잭션에서 INSERT → 500 | - |
| POST | `/user/saveUser` | 유저 저장 (중복 아이디면 400 `CODE0008`) | (없음) |

### 메시지 `/message`

| Method | URL | 설명 | 성공 메시지 |
|---|---|---|---|
| GET | `/message/findMessageList` | 메시지 검색 (코드 / 내용 / 사용여부) | CODE0009 |
| POST | `/message/saveMessage` | 신규(`status=C`) / 수정(`status=U`) | CODE0005 |
| DELETE | `/message/deleteMessages` | 선택 메시지 삭제 (useYn = N, 소프트 삭제) | CODE0007 |
| GET | `/message/findMessageCodeDupCheck` | 메시지 코드 중복 확인 | CODE0002 (중복) / CODE0003 (사용 가능) |
| GET | `/message/getMessageText` | 화면용 메시지 일괄 조회 (alert 없음) | - |

<br>

## 메시지 코드

`InitDataRunner` 가 넣는 기본 코드입니다. 화면의 **메시지 관리**에서 추가 · 수정할 수 있습니다.

| 코드 | 문구 | 사용처 |
|---|---|---|
| CODE0001 | 삭제할 메시지를 선택하세요. | 메시지 삭제 — 화면 입력 체크 |
| CODE0002 | 이미 사용 중인 메시지 코드입니다. | 메시지 중복 확인 / 신규 저장 시 중복 (400) |
| CODE0003 | 사용 가능한 메시지 코드입니다. | 메시지 중복 확인 |
| CODE0004 | 수정할 메시지가 존재하지 않습니다. | 메시지 수정 시 대상 없음 (400) |
| CODE0005 | 정상적으로 저장 하였습니다. | 저장 성공 |
| CODE0007 | 정상적으로 삭제 하였습니다. | 삭제 성공 |
| CODE0008 | 이미 등록된 유저 입니다. | 유저 저장 시 중복 아이디 (400) |
| CODE0009 | 정상적으로 조회 하였습니다. | 조회 성공 |

`tb_message` 에 없는 코드로 예외가 나면 `"정의되지 않은 메세지 입니다."` 가 표시됩니다.

<br>

## 개발 표준

### 서비스 메서드 이름

| 용도 | 접두어 | 트랜잭션 |
|---|---|---|
| 조회 | `find`, `get`, `select` | 읽기 전용 |
| 저장 / 신규 | `save` | 쓰기 |
| 수정 | `update` | 쓰기 |
| 삭제 | `delete` | 쓰기 |

> 조회 메서드는 반드시 조회 접두어로 시작합니다. 그 외 이름(`check...`, `process...`)은 쓰기 트랜잭션이 걸립니다.

### 컨트롤러

```java
@PostMapping("/findUserList")
public ResponseEntity<ApiResponse<List<UserDTO>>> findUserList() {
    List<UserDTO> findUserList = userService.findUserList();          // 실패하면 예외가 밖으로 나감
    ApiResponse<List<UserDTO>> apiResponse = ApiResponse.success(findUserList, "CODE0009");
    ResponseEntity<ApiResponse<List<UserDTO>>> response = ResponseEntity.ok(apiResponse);
    return response;                                                  // return 은 변수로
}
```

- try-catch 를 쓰지 않습니다. (예외는 `GlobalExceptionHandler` 가 처리)
- 엔티티를 반환하지 않고 DTO 로 반환합니다. (엔티티 ↔ DTO 변환은 서비스에서)
- 알림이 필요하면 `success(data, "코드")`, 필요 없으면 `success(data)`

### 서비스

- 비즈니스 규칙 위반은 `if` 로 검사 후 `throw new BizException("코드")`
- 알 수 없는 오류는 잡지 않습니다. (`handleException` → 500)
- try-catch 는 **특정 예외를 바꾸거나 / 재시도 / 대체 처리**가 필요할 때만, 잡았으면 다시 `throw`

### 화면

- 모든 서버 호출은 `common.js` 의 `ajaxRequest`
- 화살표 함수 대신 `function` 사용
- 스타일은 `common.css` 클래스 사용 (`card`, `form-row`, `btn`, `btn-primary`, `btn-danger`, `data-table`)

<br>

## 남은 작업

현재 코드 기준으로 정리가 필요한 부분입니다.

- [ ] `UserController.saveUser` 를 `ApiResponse.success(null, "CODE0005")` 로 변경 (지금은 바디 없이 200 → 저장 성공 alert 없음)
- [ ] 유저 아이디 **중복 확인** API / 버튼 추가 (메시지 중복 확인과 같은 구조)
- [ ] `MessageService.saveMessage` 의 `BizException("잘못된 상태 코드입니다.")` → 메시지 코드로 변경
- [ ] `TEST0001`(유저 0건), `TEST0004`(삭제 대상 없음) 를 `tb_message` 에 등록하거나 정식 코드로 변경
- [ ] `message.html` 의 `getMessageText(COMMON_MESSAGES_CODE)` 호출 주석 해제 (지금은 `getMsg` 기본 문구로 동작)
- [ ] `UserDTO.fromUserEntity` 에서 `password` 제외 (조회 응답에 비밀번호 노출)
- [ ] `tb_message.messageCode` unique 제약 추가
- [ ] 디버깅용 `System.out.println` 정리 → `log` 사용
- [ ] `InitDataRunner` 의 CODE0002 문구 끝 마침표 중복(`..`) 수정
- [ ] (학습용 한계) 비밀번호 평문 저장 — 실제 서비스라면 암호화 필요

<br>

## 상세 문서

| 문서 | 내용 |
|---|---|
| [01. 트랜잭션](docs/01-transaction.md) | AOP 용어, TransactionConfig, readOnly 실습, 롤백 규칙, 체크 예외 |
| [02. 예외 / 응답 처리](docs/02-exception-response.md) | ApiResponse, BizException, 두 Handler 의 호출 흐름, try-catch 사용 기준, ResponseEntity |
| [03. 프론트 공통 처리 / 메시지](docs/03-frontend-message.md) | ajaxRequest, silent, 메시지 관리 기준, 중복 확인 패턴, 화면 구조 |
