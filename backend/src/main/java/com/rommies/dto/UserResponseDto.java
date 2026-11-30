package com.rommies.dto;

import com.rommies.enums.Role;

public class UserResponseDto {
  private String username;
  private String email;
  private Role role;

  public UserResponseDto(String username, String email, Role role) {
    this.username = username;
    this.email = email;
    this.role = role;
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
}
