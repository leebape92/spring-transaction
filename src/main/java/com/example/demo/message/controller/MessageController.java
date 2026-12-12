package com.example.demo.message.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.config.exception.ApiResponse;
import com.example.demo.message.dto.MessageDTO;
import com.example.demo.message.service.MessageService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {

	private final MessageService messageService;
	
    /**
     * 메시지 조회
     * @param MessageDTO
     * @return List<MessageDTO>
     */
	@GetMapping("/findMessageList")
	public ResponseEntity<ApiResponse<List<MessageDTO>>> findMessageList(@ModelAttribute MessageDTO messageDTO) {
	    List<MessageDTO> messageList = messageService.findMessageList(messageDTO);
	    ApiResponse<List<MessageDTO>> apiResponse = ApiResponse.success(messageList,"CODE0009");
	    ResponseEntity<ApiResponse<List<MessageDTO>>> response = ResponseEntity.ok(apiResponse);
	    return response;
	}

	/**
	 * 메시지 저장
	 */
	@PostMapping("/saveMessage")
	public ResponseEntity<ApiResponse<MessageDTO>> saveMessage(@RequestBody MessageDTO messageDTO) {
	    MessageDTO saved = messageService.saveMessage(messageDTO);
	    ApiResponse<MessageDTO> apiResponse = ApiResponse.success(saved, "CODE0005");   // CODE0005:정상적으로 저장 하였습니다.
	    ResponseEntity<ApiResponse<MessageDTO>> response = ResponseEntity.ok(apiResponse);
	    return response;
	}

	/**
	 * 메시지 삭제
	 */
	@DeleteMapping("/deleteMessages")
	public ResponseEntity<ApiResponse<Void>> deleteMessages(@RequestBody List<MessageDTO> messageDTOList) {
	    messageService.deleteMessages(messageDTOList);
	    ApiResponse<Void> apiResponse = ApiResponse.success(null, "CODE0007");          // 정상적으로 삭제 하였습니다.
	    ResponseEntity<ApiResponse<Void>> response = ResponseEntity.ok(apiResponse);
	    return response;
	}

	/**
	 * 메시지 중복 체크
	 * 중복 여부는 오류가 아니라 "결과" 이므로 성공 응답 + 결과에 맞는 메시지 코드
	 */
	@GetMapping("/findMessageCodeDupCheck")
	public ResponseEntity<ApiResponse<Boolean>> findMessageCodeDupCheck(@RequestParam("messageCode") String messageCode) {
	    boolean messageDupChk = messageService.findMessageCodeDupCheck(messageCode);
	    String resultMessageCode = messageDupChk ? "CODE0002" : "CODE0003";            // 중복 / 사용 가능
	    ApiResponse<Boolean> apiResponse = ApiResponse.success(messageDupChk, resultMessageCode);
	    ResponseEntity<ApiResponse<Boolean>> response = ResponseEntity.ok(apiResponse);
	    return response;
	}

	/**
	 * 프론트 메시지 조회 (데이터만 전달, alert 없음)
	 */
	@GetMapping("/getMessageText")
	public ResponseEntity<ApiResponse<Map<String, String>>> getMessageText(@RequestParam("messageCodes") List<String> messageCodes) {
	    Map<String, String> messagesText = messageService.getMessageText(messageCodes);
	    ApiResponse<Map<String, String>> apiResponse = ApiResponse.success(messagesText);   // 코드 없음 → alert 없음
	    ResponseEntity<ApiResponse<Map<String, String>>> response = ResponseEntity.ok(apiResponse);
	    return response;
	}


}
