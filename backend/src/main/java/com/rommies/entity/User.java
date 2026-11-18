package com.rommies.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String role;

    @Column(name = "profile_pic")
    private String profilePic;

    @Column(name = "phone_number")
    private String phoneNumber;

    @ManyToMany(mappedBy = "users")
    private List<Habits> habits = new ArrayList<>();

    public User() {
    }

    public User(Long id, String username, String password, String email, String role, String profilePic, String phoneNumber) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.role = role;
        this.profilePic = profilePic;
        this.phoneNumber = phoneNumber;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getProfilePic() {
        return profilePic;
    }

    public void setProfilePic(String profilePic) {
        this.profilePic = profilePic;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public List<Habits> getHabits() {
        return habits;
    }

    public void setHabits(List<Habits> habits) {
        this.habits = habits;
    }

    public void addHabit(Habits habit) {
        if (!habits.contains(habit)) {
            habits.add(habit);
        }
        if (!habit.getUsers().contains(this)) {
            habit.getUsers().add(this);
        }
    }

    public void removeHabit(Habits habit) {
        habits.remove(habit);
        habit.getUsers().remove(this);
    }
}
