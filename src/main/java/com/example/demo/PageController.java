package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 화면(HTML) 이동 전용 컨트롤러
 * - @Controller : 반환값을 templates/ 아래 HTML 파일 이름으로 인식
 * - 데이터(JSON) API 는 UserController, MessageController (@RestController) 에서 처리
 */
@Controller
public class PageController {

    // 대시보드 : templates/home.html
    @GetMapping("/")
    public String home() {
        return "home";
    }

    // 유저 관리 : templates/user.html
    @GetMapping("/user")
    public String userPage() {
        return "user";
    }

    // 메시지 관리 : templates/message.html
    @GetMapping("/message")
    public String messagePage() {
        return "message";
    }

}