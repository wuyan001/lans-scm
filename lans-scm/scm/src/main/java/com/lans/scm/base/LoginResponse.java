package com.lans.scm.base;

import lombok.Data;

@Data
public class LoginResponse {
    private int code;
    private Data data;
    @lombok.Data
    public class  Data{
        private String username;
        private String[] roles;
        private String accessToken;
        private String refreshToken;
        private String expires;
    }
}
