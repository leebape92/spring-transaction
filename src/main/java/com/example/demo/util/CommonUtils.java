package com.example.demo.util;

public class CommonUtils {

	// 공통유틸파일 생성 필요
	// 필요한 이유: 화면에서 검색어를 비워 두고 조회하면 보통 null이 아니라 ""이 넘어와요.
	// 쿼리가 :messageCode IS NULL OR m.messageCode = :messageCode 형태라면 ""은 null이 아니니까
	// messageCode = '' 조건이 붙고, 결과가 0건이 돼요. emptyToNull이 그걸 막아주고 있는 거예요. 엔티티로 바꿔서 넘겨도 필드 값은 여전히 ""이라서 상황은 같아요.
	public static  String emptyToNull(String value) {
		return (value == null || value.trim().isEmpty()) ? null : value;
	}
	
}
