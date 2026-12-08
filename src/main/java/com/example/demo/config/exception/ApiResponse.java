package com.example.demo.config.exception;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ApiResponse<T> {
    private String code;        // 결과 코드 : "SUCCESS" 또는 에러 코드
    private String message;     // 화면에 보여줄 문구 (성공/실패 모두)
    private T data;             // 실제 반환 데이터 (DTO, null 등)

    @JsonIgnore                 // 응답 JSON 에는 포함하지 않음 (서버 내부용)
    private String messageCode; // 성공 메시지 코드 → GlobalResponseHandler 가 message 로 변환

    // 성공 : 메시지 없음 (alert 없이 데이터만 줄 때)
    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode("SUCCESS");
        response.setData(data);
        return response;
    }

    // 성공 : 메시지 코드 지정 (조회, 저장, 삭제 등)
    public static <T> ApiResponse<T> success(T data, String messageCode) {
        ApiResponse<T> response = success(data);
        response.setMessageCode(messageCode);
        return response;
    }

    // 실패 : GlobalExceptionHandler 에서 사용
    public static <T> ApiResponse<T> fail(String code, String message) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode(code);
        response.setMessage(message);
        return response;
    }
}