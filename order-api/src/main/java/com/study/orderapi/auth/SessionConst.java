package com.study.orderapi.auth;

/** Redis 세션에 저장하는 값의 이름표 */
public final class SessionConst {

    public static final String USER_ID = "LOGIN_USER_ID";
    public static final String USERNAME = "LOGIN_USERNAME";

    /** 인터셉터가 로그인 사용자 id를 요청에 붙여둘 때 쓰는 이름 */
    public static final String REQUEST_USER_ID = "loginUserId";

    private SessionConst() {
    }
}
