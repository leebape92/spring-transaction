package com.example.demo.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.user.entity.UserEntity;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
	
	// 메서드 이름만으로 쿼리 자동 생성
    // select count(*) > 0 from tb_user where username = ?
	boolean existsByUsername(String username);
}
