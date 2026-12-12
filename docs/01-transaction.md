# 01. 트랜잭션

> 관련 코드 : `config/transaction/TransactionConfig.java`, `user/service/UserService.java`

<br>

## 1. 왜 AOP 로 트랜잭션을 거는가

서비스 메서드마다 `@Transactional` 을 붙이는 대신, **설정 한 곳에서 "어떤 메서드에 어떤 트랜잭션을 걸지"** 를 정합니다.

- 서비스 코드에는 비즈니스 로직만 남음
- 메서드 이름만 표준대로 지으면 트랜잭션이 자동 적용 → 누락 / 실수 감소

### AOP 용어

| 용어 | 의미 | 이 프로젝트에서 |
|---|---|---|
| Aspect | 공통 부가기능 묶음 | 트랜잭션 |
| Advice | 실제로 실행될 부가기능 코드 | `TransactionInterceptor` (시작 / 커밋 / 롤백) |
| Join Point | 부가기능이 끼어들 수 있는 시점 | 서비스 메서드 호출 |
| Pointcut | 적용할 대상을 고르는 표현식 | `execution(* com.example.demo..service..*(..))` |
| Advisor | Pointcut + Advice | `customTransactionAdvisor` |

<br>

## 2. TransactionConfig 구성

```
customTransactionInterceptor (Advice)
 ├─ readOnlyTx : readOnly = true,  PROPAGATION_REQUIRED
 ├─ writeTx    : readOnly = false, PROPAGATION_REQUIRED, 모든 Exception 롤백
 └─ 메서드 이름 → 속성 매핑 (NameMatchTransactionAttributeSource)

customTransactionAdvisor (Advisor)
 └─ Pointcut : com.example.demo 아래 모든 service 패키지
```

### 메서드 이름 매핑

| 패턴 | 속성 |
|---|---|
| `get*`, `find*`, `select*` | readOnlyTx |
| `save*`, `update*`, `delete*` | writeTx |
| `*` (위에 없는 모든 이름) | writeTx — 트랜잭션 누락 방지 |

더 구체적인 패턴이 우선합니다. (`findUser` → `find*` 가 `*` 보다 우선)

### 설정 시 주의했던 점

- **`@Qualifier("customTransactionInterceptor")`**
  스프링 부트가 `@Transactional` 처리용 `TransactionInterceptor` 빈을 따로 등록하기 때문에, 이름으로 우리 인터셉터를 지정해야 합니다.
- **생성자 파라미터 타입은 `TransactionManager`**
  `PlatformTransactionManager` 로 받으면 deprecated 생성자 `TransactionInterceptor(PlatformTransactionManager, ...)` 가 선택되어 취소선이 표시됩니다.
- **서비스에 `@Transactional` 을 같이 붙이지 않기**
  이 설정과 겹쳐 트랜잭션 인터셉터가 두 번 적용됩니다.

<br>

## 3. 핵심 실습 : readOnly 트랜잭션에서 저장하면?

```java
// find* → 읽기 전용 트랜잭션
public List<UserDTO> findUserList500() {
    List<UserEntity> findUserAll = userRepository.findAll();

    UserEntity user = new UserEntity();
    user.setUsername("testUser3");
    user.setPassword("1234");
    userRepository.save(user);      // ← 읽기 전용인데 INSERT

    ...
}
```

### 결과

```
org.springframework.orm.jpa.JpaSystemException: could not execute statement
  [Connection is read-only. Queries leading to data modification are not allowed]
  [insert into tb_user (password,username) values (?,?)]
```

### 동작 순서

1. `findUserList500()` 호출 → 이름이 `find` 로 시작 → **readOnly 트랜잭션 시작**, DB 커넥션도 read-only
2. `userRepository.save()` 는 새 트랜잭션을 만들지 않고 **기존 트랜잭션에 참여** (`PROPAGATION_REQUIRED`) → 같은 read-only 커넥션 사용
3. MySQL 드라이버가 INSERT 거부 → `SQLException`
4. 스프링이 `JpaSystemException`(런타임 예외)으로 변환 → 트랜잭션 **롤백**
5. `GlobalExceptionHandler.handleException` → **500** 응답

### 정상으로 만들려면

- 조회만 할 거면 → `save` 부분 삭제
- 조회와 저장을 같이 해야 하면 → 메서드 이름을 `save*` / `update*` 로 (쓰기 트랜잭션)

> **이 프로젝트에서는 메서드 이름이 곧 트랜잭션 종류입니다.**

### readOnly 에서 쓰기가 항상 에러가 나지는 않는다

| 경우 | 결과 |
|---|---|
| 새 데이터 INSERT (위 실습) | MySQL 이 거부 → 예외 |
| 기존 엔티티 값만 변경 (변경 감지) | readOnly 라 flush 안 됨 → **에러 없이 저장 안 됨** (찾기 어려운 버그) |
| H2 같은 DB | `setReadOnly(true)` 를 힌트로만 보고 무시 → 저장됨 |

<br>

## 4. 롤백 규칙과 체크 예외

`RuleBasedTransactionAttribute` 의 기본 롤백 대상은 `RuntimeException` 과 `Error` 뿐입니다.
체크 예외(`IOException` 등)가 나면 **커밋**되어 버립니다.

그래서 쓰기 트랜잭션에 아래 규칙을 추가했습니다.

```java
writeTx.setRollbackRules(Collections.singletonList(new RollbackRuleAttribute(Exception.class)));
```

### 예외 분류

```
Throwable
 ├─ Error                                   → 기본 롤백 O
 └─ Exception                               → 체크 예외 (기본 롤백 X → 규칙 추가로 롤백 O)
     ├─ IOException, SQLException, ParseException ...
     └─ RuntimeException                    → 언체크 예외 (기본 롤백 O)
         ├─ NullPointerException, IllegalArgumentException
         ├─ DataAccessException (스프링 DB 예외)
         └─ BizException (직접 만든 예외)
```

### 자주 만나는 체크 예외

| 예외 | 발생 상황 |
|---|---|
| `IOException` | 파일 읽기/쓰기, 엑셀 업로드·다운로드 |
| `SQLException` | JDBC 직접 사용 |
| `ParseException` | `SimpleDateFormat.parse()` |
| `InterruptedException` | `Thread.sleep()` |
| `URISyntaxException` | 잘못된 주소로 `new URI()` |

> JPA 를 쓰면 DB 오류는 이미 `DataAccessException`(런타임)으로 바뀌어 롤백됩니다.
> 이 규칙이 실제로 필요한 건 **파일 / 날짜 파싱 / 외부 연동** 같은 DB 밖 작업입니다.

### 롤백 예시

```java
public void saveUserWithFile(UserDTO userDTO, MultipartFile file) throws IOException {
    userRepository.save(userEntity);          // 1. INSERT
    file.transferTo(new File("/upload/"));    // 2. IOException
}
```

- 규칙 없음 → 커밋 (파일은 없는데 유저만 저장됨)
- 규칙 있음 → 롤백 (INSERT 취소)

<br>

## 5. 정리

- 서비스 메서드 이름 = 트랜잭션 종류 (`find*` 읽기 / `save*` 쓰기)
- readOnly 안에서 `save()` 하면 MySQL 에서 예외 → 롤백 → 500
- 쓰기 트랜잭션은 체크 예외에서도 롤백되도록 규칙 추가
- 서비스에서 예외를 잡아 삼키면 **롤백되지 않음** → 잡았으면 반드시 다시 `throw` ([02 문서](02-exception-response.md#5-try-catch-사용-기준))
