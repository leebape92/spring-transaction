package com.example.demo.message.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.message.entity.MessageEntity;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {

	// 메세지코드 확인
	Optional<MessageEntity> findByMessageCode(String messageCode);
	
	
	// 메시지코드 조회
    @Query("SELECT m FROM MessageEntity m " +
    		"WHERE (:useYn IS NULL OR m.useYn = :useYn) " +
    		"AND (:messageCode IS NULL OR m.messageCode LIKE %:messageCode%) " +
    		"AND (:messageText IS NULL OR m.messageText LIKE %:messageText%) " +
    		"ORDER BY m.messageCode ASC") // 정렬 추가 (오름차순: ASC, 내림차순: DESC)
    List<MessageEntity> findMessageList(
        @Param("messageCode") String messageCode,
        @Param("messageText") String messageText,
        @Param("useYn") String useYn
    );
    
    // 메시지코드 존재 여부
    boolean existsByMessageCode(String messageCode);
    
    // 코드 리스트에 해당하는 메시지 조회
    List<MessageEntity> findByMessageCodeIn(List<String> messageCodes);
    
//    findBy+entity에서 정의한 컬럼네임 + In
//    SELECT * FROM tb_message
//    WHERE messageCode IN (?, ?, ?, ...);
    
}