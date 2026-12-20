package com.study.orderapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.study.orderapi.common.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4); // 테스트는 빠르게
        authService = new AuthService(userRepository, passwordEncoder);
    }

    @Test
    void 이미_있는_아이디로_가입하면_409() {
        when(userRepository.existsByUsername("chan")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup("chan", "password123"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(userRepository, never()).save(any());
    }

    @Test
    void 가입하면_비밀번호는_해시로_저장된다() {
        when(userRepository.existsByUsername("chan")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.signup("chan", "password123");

        assertThat(saved.getPassword()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.getPassword())).isTrue();
    }

    @Test
    void 비밀번호가_틀리면_401() {
        User user = new User("chan", passwordEncoder.encode("correct-pw"));
        when(userRepository.findByUsername("chan")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login("chan", "wrong-pw"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void 비밀번호가_맞으면_로그인_성공() {
        User user = new User("chan", passwordEncoder.encode("correct-pw"));
        when(userRepository.findByUsername("chan")).thenReturn(Optional.of(user));

        assertThat(authService.login("chan", "correct-pw").getUsername()).isEqualTo("chan");
    }
}
