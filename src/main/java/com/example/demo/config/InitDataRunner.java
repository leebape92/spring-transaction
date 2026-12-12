package com.example.demo.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.example.demo.message.entity.MessageEntity;
import com.example.demo.message.repository.MessageRepository;
import com.example.demo.user.entity.UserEntity;
import com.example.demo.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 서버 기동 시 기본 데이터 생성
 * - ApplicationRunner : 스프링이 다 뜬 뒤 run() 을 한 번 실행
 * - @Profile("local") : local 프로파일에서만 실행 (운영 DB 에는 들어가지 않음)
 * - 이미 있는 데이터는 건너뛰므로 서버를 여러 번 재시작해도 중복되지 않음
 */
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class InitDataRunner implements ApplicationRunner {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    @Override
    public void run(ApplicationArguments args) {
        initMessages();
        initUsers();
    }

    // 에러 메시지 (GlobalExceptionHandler 에서 코드로 조회하는 문구)
    private void initMessages() {
        saveMessageIfNotExists("CODE0001", "삭제할 메시지를 선택하세요.");
        saveMessageIfNotExists("CODE0002", "이미 사용 중인 메시지 코드입니다..");
        saveMessageIfNotExists("CODE0003", "사용 가능한 메시지 코드입니다.");
        saveMessageIfNotExists("CODE0004", "수정할 메시지가 존재하지 않습니다.");
        saveMessageIfNotExists("CODE0005", "정상적으로 저장 하였습니다.");
        saveMessageIfNotExists("CODE0007", "정상적으로 삭제 하였습니다.");
        saveMessageIfNotExists("CODE0008", "이미 등록된 유저 입니다.");
        saveMessageIfNotExists("CODE0009", "정상적으로 조회 하였습니다.");
        
    }

    // 테스트용 유저 (테이블이 비어 있을 때만)
    private void initUsers() {
        if (userRepository.count() == 0) {
            userRepository.save(newUser("user1", "1234"));
            userRepository.save(newUser("user2", "1234"));
            log.info("[InitData] 기본 유저 생성");
        }
    }

    private void saveMessageIfNotExists(String code, String text) {
        boolean exists = messageRepository.findByMessageCode(code).isPresent();
        if (!exists) {
            MessageEntity entity = new MessageEntity();
            entity.setMessageCode(code);
            entity.setMessageText(text);
            entity.setUseYn("Y");
            messageRepository.save(entity);
            log.info("[InitData] 메시지 생성 : {}", code);
        }
    }

    private UserEntity newUser(String username, String password) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(password);
        return user;
    }
}
