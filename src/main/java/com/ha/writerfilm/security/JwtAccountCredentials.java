package com.ha.writerfilm.security;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JwtAccountCredentials {
    private String id;
    private String password;
}
