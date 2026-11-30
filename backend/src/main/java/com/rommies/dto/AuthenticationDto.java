package com.rommies.dto;

public class AuthenticationDto {
  private String email;
  private String firebaseUid;

  public AuthenticationDto(String email, String firebaseUid) {
    this.email = email;
    this.firebaseUid = firebaseUid;
  }

  public String getEmail() {
    return email;
  }
  
  public String getFirebaseUid() {
    return firebaseUid;
  }
}
