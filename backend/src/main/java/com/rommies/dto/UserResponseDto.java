package com.rommies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rommies.enums.Role;

public class UserResponseDto {
  private final Long id;
  private final String username;
  private final String email;
  private final Role role;
  private final boolean isVerified;

  public UserResponseDto(Long id, String username, String email, Role role, boolean isVerified) {
    this.id = id;
    this.username = username;
    this.email = email;
    this.role = role;
    this.isVerified = isVerified;
  }

  public Long getId() {
    return id;
  }

  public String getUsername() {
    return username;
  }

  public String getEmail() {
    return email;
  }

  public Role getRole() {
    return role;
  }

  @JsonProperty("isVerified")
  public boolean isVerified() {
    return isVerified;
  }
}
