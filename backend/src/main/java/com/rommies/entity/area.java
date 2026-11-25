package com.rommies.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity(name = "Area")
@Table(name = "area")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class area {

    @Id
    @Column(name="area_id")
    private long id;

    @Column(name = "area_name")
    private String name;

    @Column(name = "governate_id")
    private Long governateId;

}
