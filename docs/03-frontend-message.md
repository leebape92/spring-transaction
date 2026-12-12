# 03. 프론트 공통 처리 / 메시지

> 관련 코드 : `static/js/common.js`, `static/css/common.css`, `templates/`

<br>

## 1. 목표

- 어느 화면에서 호출하든 **같은 방식**으로 동작한다.
- 서버 호출은 `ajaxRequest` 하나로 통일한다.
- 실패 alert 는 **항상**, 성공 alert 는 **서버가 메시지 코드를 붙인 요청만**.

```
버튼 클릭 → 화면 함수 → common.js ajaxRequest → Controller → Service
                                    ↑
                     응답의 message 가 있으면 alert
```

<br>

## 2. ajaxRequest

```javascript
async function ajaxRequest(url, { method, data = null, silent = false } = {})
```

| 옵션 | 설명 |
|---|---|
| `method` | GET / POST / PUT / DELETE (필수) |
| `data` | GET → 쿼리스트링, 그 외 → JSON 바디 |
| `silent` | `true` 면 **성공** alert 생략 (실패 alert 는 항상) |

### 동작

```
fetch 호출
 ├─ 응답 바디 읽기 (비어 있거나 JSON 이 아니어도 처리)
 ├─ 400 / 500 → message 로 alert → throw   (화면 catch 로 이동)
 └─ 200       → message 가 있고 silent 가 아니면 alert → result 반환
```

### 화면에서 쓰는 방법

```javascript
async function btnMessageSearch(silent) {
    try {
        const result = await ajaxRequest("/message/findMessageList", {
            method: "GET",
            data: searchDatas,
            silent: silent === true
        });
        const messages = result.data;    // 실제 데이터는 항상 .data
        // 화면 그리기
    } catch (err) {
        console.error(err);              // 실패 alert 는 ajaxRequest 가 이미 띄움
    }
}
```

### async / await 를 쓰는 이유

저장 → 목록 새로고침처럼 **순서대로 실행**되어야 하는 처리를 콜백 없이 위에서 아래로 읽히게 작성하기 위해서입니다.

```javascript
await ajaxRequest("/message/saveMessage", { method: "POST", data: saveData });   // 저장이 끝나야
await btnMessageSearch(true);                                                    // 목록 새로고침
```

### silent 를 쓰는 곳

저장 · 삭제 후 목록을 다시 조회하면 "저장 완료" 다음에 "조회 완료" 가 또 뜹니다. 새로고침 조회만 `silent: true` 로 넘깁니다.

> 버튼 클릭으로 호출되면 jQuery 가 첫 번째 인자로 **이벤트 객체**를 넘기므로 `silent === true` 로 비교합니다.

<br>

## 3. 메시지 관리 기준

### 문구는 어디서 오는가

| 상황 | 문구 출처 | 예 |
|---|---|---|
| 서버 처리 결과 (성공) | 서버 `ApiResponse.success(data, "코드")` | 조회 / 저장 / 삭제 완료, 중복 확인 결과 |
| 서버 처리 결과 (실패) | 서버 `BizException("코드")` | 중복 아이디, 수정 대상 없음 |
| **서버 요청 전** 입력 체크 | 화면 | 필수값 누락, 삭제 대상 미선택 |

### 화면에서 메시지를 미리 받아두는 경우

서버를 부르기 전에 막는 메시지만 미리 조회합니다.

```javascript
const COMMON_MESSAGES_CODE = [
    "CODE0001"   // 삭제할 메시지를 선택하세요.
];

$(document).ready(async function() {
    await getMessageText(COMMON_MESSAGES_CODE);   // → COMMON_MESSAGES 에 저장
});

alert(getMsg("CODE0001", "삭제할 메시지를 선택하세요."));   // 없으면 기본 문구
```

### 왜 나눴나 (자원 낭비 최소화)

| 방식 | 문구 때문에 추가로 생기는 요청 |
|---|---|
| alert 마다 문구를 서버에 따로 요청 | 매번 1번 |
| 페이지 열 때 미리 받아두기 | 페이지당 1번 (버튼을 안 눌러도) |
| **서버 응답에 문구를 같이 담기** | **0번** — 원래 가던 요청에 실려 옴 |

- 저장 · 삭제 · 중복 확인처럼 **어차피 서버에 가는 동작**은 응답에 문구를 실어 옵니다.
- 서버에 가지 않는 입력 체크만 미리 받아둡니다.
- 결과적으로 **"메시지는 서버가 준다"** 하나의 규칙으로 통일됩니다.

<br>

## 4. 중복 확인 패턴

메시지 코드 중복 확인 기준 (유저 아이디 중복 확인도 같은 구조)

```
[화면]                                   [서버]
입력값 변경 → check = null
[중복확인] → ajaxRequest ───────────→ findMessageCodeDupCheck
                                        boolean 결과 + 결과별 코드
          ← { data: true/false, message: "이미 사용 중 / 사용 가능" }
check = result.data  (alert 는 자동)

[저장]
 ├─ check === null  → "중복 체크를 먼저 해주세요."
 ├─ check === true  → "중복된 코드는 저장할 수 없습니다."
 └─ check === false → 저장 요청 → 서버에서 한 번 더 중복 검사 (BizException)
```

- 화면 체크 : 사용자 안내용
- 서버 체크 : 화면을 건너뛴 요청 / 동시 저장을 막는 최종 방어
- DB unique 제약 : 동시에 두 요청이 서버 체크를 통과하는 경우까지 방어

<br>

## 5. 화면 구조

### 공통 상단 메뉴

```html
<!-- 각 화면 -->
<header th:replace="~{fragments/header :: header('user')}"></header>
```

```html
<!-- fragments/header.html -->
<header th:fragment="header(active)" class="app-header">
    <a th:href="@{/}"        th:classappend="${active == 'home'} ? 'active'">대시보드</a>
    <a th:href="@{/user}"    th:classappend="${active == 'user'} ? 'active'">유저 관리</a>
    <a th:href="@{/message}" th:classappend="${active == 'message'} ? 'active'">메시지 관리</a>
</header>
```

메뉴를 추가할 때는 `header.html` 만 수정합니다.

### 레이아웃

```
header.app-header
main.container
 ├─ h1.page-title
 └─ section.card
     ├─ div.card__header  (h2.card__title + div.card__actions 버튼)
     └─ 내용 (div.form-row / div.search-bar / table.data-table)
```

### 공통 CSS 클래스

| 클래스 | 용도 |
|---|---|
| `card`, `card__header`, `card__title`, `card__actions` | 화면 영역 |
| `form-row`, `form-row--actions`, `search-bar` | 입력 폼, 조회 조건 |
| `btn`, `btn-primary`, `btn-danger` | 버튼 |
| `data-table`, `col-check`, `col-center` | 목록 표 |
| `status-text`, `empty-text` | 진행 상태, 데이터 없음 |

### 화면 코드 작성 규칙

- 서버 호출은 `ajaxRequest` 만 사용
- 화살표 함수 대신 `function`
- `return` 은 변수로
- 화면 안에 `<style>` 을 두지 않고 `common.css` 사용

<br>

## 6. 개발 중 겪은 문제

| 증상 | 원인 | 해결 |
|---|---|---|
| alert 에 `undefined` | `getMessageText` 응답을 `ApiResponse` 로 감싼 뒤에도 응답 전체를 저장 | `COMMON_MESSAGES = result.data` |
| 성공 alert 가 안 뜸 | `common.js` 가 예전 버전(`successAlert` 옵션 방식) | "message 가 있으면 alert" 방식으로 교체 |
| 같은 문구가 두 번 | 서버 문구 + 화면에 남은 `alert(COMMON_MESSAGES[...])` | 화면 alert 제거 |
| `data.forEach is not a function` | `ApiResponse` 로 감싼 뒤에도 응답을 배열로 사용 | `result.data.forEach` |
| `/favicon.ico` 오류 로그 | 브라우저 자동 요청 + `handleException` 이 `NoResourceFoundException` 까지 잡음 | 404 전용 핸들러 또는 favicon 추가 |
| 수정한 JS 가 반영 안 됨 | 브라우저 캐시 | 개발자도구 Network → Disable cache, `Ctrl + Shift + R` |
| 크롬에서 `debugger` 가 안 멈춤 | 크롬 프로필 / 설정 문제 (엣지는 정상) | 엣지 또는 새 크롬 프로필 사용 |
