
package com.threads.backend.dto;

public class CustomerLoginResponseDTO {

    private Long id;
    private String name;
    private String email;
    private String token;
    private String tokenType;
    private long expiresIn;

    public CustomerLoginResponseDTO(
            Long id,
            String name,
            String email,
            String token,
            long expiresIn) {

        this.id = id;
        this.name = name;
        this.email = email;
        this.token = token;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }
}
