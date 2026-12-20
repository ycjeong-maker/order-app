package com.study.orderapi.auth;

import com.study.orderapi.common.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User signup(String username, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USERNAME", "이미 사용 중인 아이디입니다.");
        }
        try {
            return userRepository.save(new User(username, passwordEncoder.encode(rawPassword)));
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 아이디로 가입한 경우 (DB UNIQUE 제약이 막아줌)
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USERNAME", "이미 사용 중인 아이디입니다.");
        }
    }

    @Transactional(readOnly = true)
    public User login(String username, String rawPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(AuthService::invalidCredentials);
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw invalidCredentials();
        }
        return user;
    }

    private static ApiException invalidCredentials() {
        // 아이디가 없는지, 비밀번호가 틀렸는지 구분해서 알려주지 않아요 (보안)
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "아이디 또는 비밀번호가 올바르지 않습니다.");
    }
}
