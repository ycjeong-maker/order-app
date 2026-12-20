package com.study.orderapi.auth;

import com.study.orderapi.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

/** 로그인이 필요한 API 앞에서 "입장 팔찌" 검사 */
public class LoginCheckInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        Object userId = session != null ? session.getAttribute(SessionConst.USER_ID) : null;
        if (userId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "LOGIN_REQUIRED", "로그인이 필요합니다.");
        }
        request.setAttribute(SessionConst.REQUEST_USER_ID, userId);
        return true;
    }
}
