// =====================================================================
// 공통 AJAX / 메시지 처리
//
// [응답 표준] 모든 API 는 ApiResponse 형식으로 응답한다.
//   { "code": "SUCCESS" 또는 에러코드, "message": "화면에 보여줄 문구", "data": 실제 데이터 }
//
// [메시지 표준] 문구는 서버(tb_message)가 정하고, 화면은 받은 message 를 보여주기만 한다.
//   - 실패 : 서비스 throw new BizException("코드")      → GlobalExceptionHandler 가 문구로 변환 → 400/500
//   - 성공 : 컨트롤러 ApiResponse.success(data, "코드") → GlobalResponseHandler 가 문구로 변환 → 200
//   - 성공(알림 없음) : ApiResponse.success(data)       → message 없음 → alert 없음
//   - 서버 요청 "전" 입력 체크 문구만 화면에서 getMsg("코드") 로 사용
//
// [화면 사용법]
//   try {
//       const result = await ajaxRequest("/url", { method: "POST", data: 보낼데이터 });
//       const list = result.data;   // 실제 데이터
//   } catch (err) {
//       // 실패 문구는 ajaxRequest 가 이미 alert 했으므로 화면 정리만
//   }
// =====================================================================

// 화면에서 미리 받아둔 메시지 (서버 요청 전 입력 체크용)
let COMMON_MESSAGES = {};


// asycn 사용해야하는 이유
// 내부 시스템 데이터, 기간계 데이터 등등 순서데로 작동해야하는 경우가 필요함
//
// method : GET / POST / PUT / DELETE
// data   : GET 이면 쿼리스트링, 그 외는 JSON 바디로 전송
// silent : true 이면 "성공" 문구 alert 를 생략 (저장/삭제 후 목록 새로고침 등). 실패 문구는 항상 alert
async function ajaxRequest(url, { method, data = null, silent = false } = {}) {
	if (!method) throw new Error("HTTP method가 지정되지 않았습니다.");

	const httpMethod = method.toUpperCase();
	let callUrl = url;
	const options = { method: httpMethod, headers: {} };

	if (httpMethod === "GET" && data) {
		const queryString = new URLSearchParams(data).toString();
		callUrl += callUrl.includes("?") ? "&" + queryString : "?" + queryString;
	} else if (data) {
		options.headers["Content-Type"] = "application/json; charset=UTF-8";
		options.body = JSON.stringify(data);
	}

	let result = null;

	try {
		const response = await fetch(callUrl, options);
		
		// 응답 바디 읽기 (비어 있거나 JSON 이 아닐 수 있음)
		const text = await response.text();
		if (text) {
			try {
				result = JSON.parse(text);
			} catch (jsonErr) {
				result = null;
			}
		}

		// 실패 (400, 500) : GlobalExceptionHandler 가 만든 ApiResponse
		if (!response.ok) {
			const errMsg = (result && result.message) ? result.message : "HTTP " + response.status;
			throw new Error(errMsg);
		}

		// 성공 (200) : 서버가 message 를 보낸 경우에만 alert
		if (result && result.message && !silent) {
			alert(result.message);
		}

	} catch (err) {
		alert(err.message);
		throw err;
	}

	return result;
}


// 화면에서 사용할 메시지 미리 조회 (서버 요청 전 입력 체크용)
// 사용 : await getMessageText(["CODE0001", ...]);
async function getMessageText(messageCodes) {
	try {
		const result = await ajaxRequest("/message/getMessageText", {
			method: "GET",
			data: { messageCodes: messageCodes }
		});
		COMMON_MESSAGES = (result && result.data) ? result.data : {};
	} catch (err) {
		console.error("메시지 로드 실패", err);
		COMMON_MESSAGES = {};
	}
}


// 미리 받아둔 메시지 꺼내기 (없으면 기본 문구, 기본 문구도 없으면 코드)
// 사용 : alert(getMsg("CODE0001", "삭제할 메시지를 선택하세요."));
function getMsg(code, defaultText) {
	const text = COMMON_MESSAGES[code];
	const result = text ? text : (defaultText || code);
	return result;
}