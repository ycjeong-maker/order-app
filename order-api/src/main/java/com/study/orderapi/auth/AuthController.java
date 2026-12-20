package com.study.orderapi.auth;

import com.study.orderapi.auth.AuthDtos.LoginRequest;
import com.study.orderapi.auth.AuthDtos.SignupRequest;
import com.study.orderapi.auth.AuthDtos.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @PostMapping("/signup")
    public ResponseEntity<UserResponse> signup(@Valid @RequestBody SignupRequest request) {
        User user = authService.signup(request.username(), request.password());
        log.info("회원가입 username={}", user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(user));
    }

    /** 로그인 성공 시 Redis에 세션(입장 팔찌)을 만들고, 브라우저에는 SESSION 쿠키가 내려가요 */
    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        User user = authService.login(request.username(), request.password());

        // 세션 고정 공격 방지: 기존 세션을 버리고 새로 발급
        HttpSession oldSession = httpRequest.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SessionConst.USER_ID, user.getId());
        session.setAttribute(SessionConst.USERNAME, user.getUsername());

        log.info("로그인 성공 username={}", user.getUsername());
        return UserResponse.from(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse me(@RequestAttribute(SessionConst.REQUEST_USER_ID) Long userId,
                           HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        String username = session != null ? (String) session.getAttribute(SessionConst.USERNAME) : null;
        return new UserResponse(userId, username);
    }
}
