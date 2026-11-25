package com.rommies.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "governate")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Governate {
    @Id
    @Column(name = "governate_id")
    private Long id;

    @Column(name = "governate_name")
    private String name;

}
