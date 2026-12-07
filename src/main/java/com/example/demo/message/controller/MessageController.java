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
    public ResponseEntity<ApiResponse<List<MessageDTO>>> findMessageList(@ModelAttribute  MessageDTO messageDTO) {
		List<MessageDTO> messageList = messageService.findMessageList(messageDTO);
		return ResponseEntity.ok(ApiResponse.success(messageList));
	}

    /**
     * 메시지 저장
     * @param MessageDTO
     * @return MessageDTO
     */
	@PostMapping("/saveMessage")
	public ResponseEntity<ApiResponse<MessageDTO>> saveMessage(@RequestBody MessageDTO messageDTO) {
		MessageDTO saved = messageService.saveMessage(messageDTO);
		return ResponseEntity.ok(ApiResponse.success(saved));
	}
	
    /**
     * 메시지 삭제
     * @param MessageDTO
     * @return List<MessageDTO>
     */
	@DeleteMapping("/deleteMessages")
	public ResponseEntity<ApiResponse<Void>> deleteMessages(@RequestBody List<MessageDTO> messageDTOList) {
	    messageService.deleteMessages(messageDTOList);
	    return ResponseEntity.ok(ApiResponse.success(null));
	}
	
    /**
     * 메시지 중복 체크
     * @param messageCode 
     * @return Boolean
     * 
     * @RequestParam은 1개의 HTTP 요청 파라미터를 받기 위해서 사용된다.
     * 
     */
	@GetMapping("/findMessageCodeDupCheck")
    public ResponseEntity<ApiResponse<Boolean>> findMessageCodeDupCheck(@RequestParam("messageCode") String messageCode) {
	    boolean messageDupChk = messageService.findMessageCodeDupCheck(messageCode);
		return ResponseEntity.ok(ApiResponse.success(messageDupChk));
	}
	
    /**
     * 프론트 메시지 조회
     * @param Map<String, String>
     * @return Map<String, String>
     */
	@GetMapping("/getMessageText")
    public ResponseEntity<Map<String, String>> getMessageText(@RequestParam("messageCodes") List<String> messageCodes) {
	    Map<String, String> messagesText = messageService.getMessageText(messageCodes);
	    return ResponseEntity.ok(messagesText);
	}


}
