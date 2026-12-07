package com.example.demo.user.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.demo.config.exception.BizException;
import com.example.demo.user.dto.UserDTO;
import com.example.demo.user.entity.UserEntity;
import com.example.demo.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {
	
	private final UserRepository userRepository;
	
	
	// 조회
    public List<UserDTO> findUserList() {
        List<UserEntity> findUserAll = userRepository.findAll();
        
        // isEmpty() 비어있으면 true 반환
        // 사용자가 비어있으면 에러코드 등록
        if(!findUserAll.isEmpty()) {
        	throw new BizException("TEST0001");
        }
        // 강제로 비지니스 이셉션 발생
//	    if (true) {
//	    	// ⚠️ 직접 BizException 던지기
//	    	throw new BizException("TEST0001");
//	    }
	    
	    // 읽기전용 메서드에서 저장 로직 실행하면 이셉션 오류 발생
	    UserEntity user = new UserEntity();
	    user.setUsername("testUser3");
	    user.setPassword("1234");
		userRepository.save(user); // ⚠️ 주석 처리 가능
        
	    List<UserDTO> findUserList = findUserAll.stream()
	            .map(UserDTO::fromUserEntity) // Entity → DTO 변환
	            .collect(Collectors.toList());

	    return findUserList;
    }
	
 
    
    public void saveUser(UserDTO userDTO) {
    	UserEntity userEntity = new UserEntity();
    	userEntity.setUsername(userDTO.getUsername());
    	userEntity.setPassword(userDTO.getPassword());
        userRepository.save(userEntity);
    }
	

}
