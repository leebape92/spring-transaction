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
	
	
	// 정상조회
    public List<UserDTO> findUserList() {
    	
        List<UserEntity> findUserAll = userRepository.findAll();
        
        // isEmpty() 비어있으면 true 반환
        // 사용자가 비어있으면 에러코드 등록
        if(findUserAll.isEmpty()) {
        	throw new BizException("TEST0001"); // TEST0001는 등록되어 있지 않은 메시지 코드
        }
        
	    List<UserDTO> findUserList = findUserAll.stream()
	            .map(UserDTO::fromUserEntity) // Entity → DTO 변환
	            .collect(Collectors.toList());

	    return findUserList;
    }
    
	// 400에러 발생
    public List<UserDTO> findUserList400() {
    	
        List<UserEntity> findUserAll = userRepository.findAll();
        
        // isEmpty() 비어있으면 true 반환
        // 사용자가 있으면 비지니스이셉션 호출
        if(!findUserAll.isEmpty()) {
        	throw new BizException("TEST0001");
        }
        
	    List<UserDTO> findUserList = findUserAll.stream()
	            .map(UserDTO::fromUserEntity) // Entity → DTO 변환
	            .collect(Collectors.toList());

	    return findUserList;
    }
    
	// 500에러 발생
    public List<UserDTO> findUserList500() {
    	
        List<UserEntity> findUserAll = userRepository.findAll();
        
        // 읽기전용 메서드에서 저장 이루어질때 500에러 발생
	    UserEntity user = new UserEntity();
	    user.setUsername("testUser3");
	    user.setPassword("1234");
		userRepository.save(user);
        
	    List<UserDTO> findUserList = findUserAll.stream()
	            .map(UserDTO::fromUserEntity) // Entity → DTO 변환
	            .collect(Collectors.toList());

	    return findUserList;
    }
	
 
    
    public void saveUser(UserDTO userDTO) {
        // 중복 체크 : 같은 username 이 이미 있으면 비즈니스 오류
        boolean isDuplicate = userRepository.existsByUsername(userDTO.getUsername());
        if (isDuplicate) {
            throw new BizException("CODE0008");
        }

        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(userDTO.getUsername());
        userEntity.setPassword(userDTO.getPassword());
        userRepository.save(userEntity);
    }
	

}
