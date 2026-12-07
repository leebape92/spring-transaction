package com.example.demo.message.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.demo.config.exception.BizException;
import com.example.demo.message.dto.MessageDTO;
import com.example.demo.message.entity.MessageEntity;
import com.example.demo.message.repository.MessageRepository;
import com.example.demo.util.CommonUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    
//    public MessageDTO findMessage(MessageDTO messageDTO) {
//    	
//    	System.out.println("messageDTO:::" + messageDTO);
//    	
//    	String messageCode = messageDTO.getMessageCode();
//    	
//    	// 붙이고 안붙이고 차이 더 불필요한 코드 없어짐 가독성 좋게 표현 가능한듯
////    	Optional<MessageEntity> findByMessageEntity = messageRepository.findById(messageCode)
////    	MessageEntity messageEntity = findByMessageEntity.get();
//    	// 비지니스이셉션 재호출... 고려
//    	MessageEntity findByMessageEntity = messageRepository.findById(messageCode)
//    			// 메세지 코드가 없는 경우 비지이셉션에서 제대로 처리하지 못함으로 해당 코드 입력
//    			// 근데 왜 500 에러로 떨어지지? 비지이셉션에서 처리하였지만 그 내부에서 또 예외가 발생하였기 대문에
//    			// ExceptionHandlerExceptionResolver 발생 하였음  처리필요 
//    			.orElseThrow(() -> new BizException("MSG_NOT_FOUND", "해당 메시지 코드가 존재하지 않습니다."));
//  
//    	
//    	return MessageDTO.fromMessageEntity(findByMessageEntity);
//    }
    
    /**
     * 메시지 검색 조회
     * @param MessageDTO
     * @return List<MessageDTO>
     */
    public List<MessageDTO> findMessageList(MessageDTO messageDTO) {
    	
        List<MessageEntity> findMessageEntityList = messageRepository.findMessageList(
        		CommonUtils.emptyToNull(messageDTO.getMessageCode()),
        		CommonUtils.emptyToNull(messageDTO.getMessageText()),
        		CommonUtils.emptyToNull(messageDTO.getUseYn())
        );
        
        System.out.println("findMessageEntityList :::" + findMessageEntityList);
        
        List<MessageDTO> result = new ArrayList<>();
        for (MessageEntity findMessageEntity : findMessageEntityList) {
            MessageDTO data = MessageDTO.fromMessageEntity(findMessageEntity);
            result.add(data);
        }
        return result;
    }
    
    /**
     * 메시지 저장
     * @param MessageDTO
     * @return MessageDTO
     */
    public MessageDTO saveMessage(MessageDTO messageDTO) {
        Optional<MessageEntity> foundMessage = messageRepository.findByMessageCode(messageDTO.getMessageCode());
        
        MessageEntity messageEntity;
        
        if("C".equals(messageDTO.getStatus())) {
        	
        	if(foundMessage.isPresent()) {
        		throw new BizException("CODE0002");
        	}
        	
            messageEntity = new MessageEntity();
            messageEntity.setMessageCode(messageDTO.getMessageCode()); // 신규 생성 시 코드 설정
        	
        } else if("U".equals(messageDTO.getStatus())) {
        	
        	messageEntity = foundMessage.orElseThrow(() -> new BizException("CODE0004"));

        } else {
        	throw new BizException("잘못된 상태 코드입니다.");
        }
        
        messageEntity.setMessageText(messageDTO.getMessageText());
        messageEntity.setMessageDes(messageDTO.getMessageDes());
        messageEntity.setUseYn(messageDTO.getUseYn());

        // 저장
        messageRepository.save(messageEntity);
        
		return messageDTO;
    }

    /**
     * 메시지 삭제
     * @param MessageDTO
     * @return List<MessageDTO>
     */
    public void deleteMessages(List<MessageDTO> messageDTOList) {
    	
    	List<MessageEntity> deleteEntities = new ArrayList<>();
        
        for (MessageDTO messageDTO : messageDTOList) {
            System.out.println("messageDTO:::" + messageDTO);

            // 메시지 존재 여부 확인
            MessageEntity messageEntity = messageRepository.findByMessageCode(messageDTO.getMessageCode())
                    .orElseThrow(() -> new BizException("TEST0004")); // 존재하지 않는 메시지 코드 예외

            messageEntity.setUseYn("N");
            
            deleteEntities.add(messageEntity);

        }
        
        System.out.println("deleteEntities:::" + deleteEntities);
        
        messageRepository.saveAll(deleteEntities);

    }
    
    /**
     * 백엔드 비지니스 메시지 조회
     * @param String
     * @return String
     */
    public String findErrorMessageText(String errorCode) {
    	
    	// Optional 자바8부터도입
    	// null값을 명시적이고 안전하게 처리 가능
    	// NullPointerException 발생 가능성을 줄이고, null체크 코드 대체 가능
    	
    	// optional 안보이는데? 어떻게 사용되고있는걸까
    	// JpaRepository는 내부적으로 CrudRepository를 상속 > CrudRepository findByMessageCode의 리턴값이 optional
//    	.map(...)	Optional이 있을 때 안의 값을 꺼내는 방식
//    	.orElse(...)	Optional이 비었을 때 기본값 지정
    	
        String message = messageRepository.findByMessageCode(errorCode)
            .map(MessageEntity::getMessageText)
            .orElse("정의되지 않은 메세지 입니다.");
        return message;
        
    }
    
    /**
     * 메시지 중복 체크
     * @param Map<String, String>
     * @return boolean
     */
    public boolean findMessageCodeDupCheck(String messageCode) {
    	//값이 존재하면 : true, 존재하지 않으면 : fasle
        boolean isDuplicated = messageRepository.existsByMessageCode(messageCode);
        return isDuplicated;
    }

    /**
     * 프론트 메시지 조회
     * @param Map<String, String>
     * @return Map<String, String>
     */
    public Map<String, String> getMessageText(List<String> messageCodes) {
        List<MessageEntity> messageEntities = messageRepository.findByMessageCodeIn(messageCodes);
        System.out.println("messageEntities:::" + messageEntities);

        Map<String, String> messages = new HashMap<>();
        for (MessageEntity messageEntity : messageEntities) {
            messages.put(messageEntity.getMessageCode(), messageEntity.getMessageText());
        }
        return messages;
    }

}
