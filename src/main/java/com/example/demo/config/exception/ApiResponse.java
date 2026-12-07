package com.example.demo.config.exception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private String code;       // 성공 코드 (예: "SUCCESS")
    private String message;    // 실패 메시지 비지니스이셉션
    private T data;            // 실제 반환 데이터 (DTO, null 등)

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("SUCCESS", null, data);
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(code, message, null);
    }

}
