package com.example.demo.config.exception;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import com.example.demo.message.service.MessageService;

import lombok.RequiredArgsConstructor;

/**
 * 성공 응답 공통 처리
 *
 * GlobalResponseHandler  : 컨트롤러가 정상 반환한 응답이 브라우저로 나가기 직전에 끼어든다 (성공)
 *
 * ApiResponse 에 messageCode 가 있으면 tb_message 에서 문구를 조회해 message 에 채운다.
 */
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalResponseHandler implements ResponseBodyAdvice<Object> {

    private final MessageService messageService;

    // 모든 컨트롤러 응답에 적용
    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    // 응답 바디가 JSON 으로 바뀌기 직전에 호출됨
    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request, ServerHttpResponse response) {

        if (body instanceof ApiResponse<?> apiResponse) {
            boolean hasMessageCode = apiResponse.getMessageCode() != null;
            boolean hasNoMessage = apiResponse.getMessage() == null;

            if (hasMessageCode && hasNoMessage) {
                String messageText = messageService.findErrorMessageText(apiResponse.getMessageCode());
                apiResponse.setMessage(messageText);
            }
        }
        return body;
    }
}
