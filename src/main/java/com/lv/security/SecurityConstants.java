package com.lv.security;

public enum SecurityConstants {
    TOKEN_PREFIX("Bearer "),
    HEADER_STRING("Authorization"),
    TOKEN_SECRET("dV7m9eFK6x0aJXkM4Nxk7aG5ryncn04y7vSEdHHfDBWuPQM6CnDwpzBZbEBfhb5A");

    SecurityConstants(String value) {
        this.value = value;
    }

    private final String value;

    public String getValue() {
        return value;
    }
}
