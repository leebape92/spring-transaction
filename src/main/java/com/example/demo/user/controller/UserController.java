package com.example.demo.user.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.config.exception.ApiResponse;
import com.example.demo.config.exception.BizException;
import com.example.demo.user.dto.UserDTO;
import com.example.demo.user.entity.UserEntity;
import com.example.demo.user.service.UserService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;
	
//	@PostMapping("/findUserList")
//	public ResponseEntity<?> findUserList() {
//	    ResponseEntity<?> response;
//
//	    try {
//	        List<UserDTO> findUserList = userService.findUserList();
//	        response = ResponseEntity.ok(findUserList);
//	    } catch (BizException e) {
//	        ApiResponse<String> error = ApiResponse.fail(e.getErrorCode(), e.getMessage());
//	        response = ResponseEntity.badRequest().body(error);
//	    }
//
//	    return response;
//	}
    
	// try catch 사용하지 않는 이유
	@PostMapping("/findUserList")
	public ResponseEntity<List<UserDTO>> findUserList() {
	    List<UserDTO> findUserList = userService.findUserList();
	    ResponseEntity<List<UserDTO>> response = ResponseEntity.ok(findUserList);
	    return response;
	}
	
    @PostMapping("/saveUser")
    public ResponseEntity<Void> saveUser(@RequestBody UserDTO userDTO) {
    	System.out.println("saveUser userDTO ::: " + userDTO);
    	
        userService.saveUser(userDTO);
        return ResponseEntity.ok().build();
    }
	
}
