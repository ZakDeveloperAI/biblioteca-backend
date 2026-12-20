package com.biblioteca.entity;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("DVD")
public class Dvd extends Item {

    private Integer durationMinutes;

    private String director;

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getDirector() {
        return director;
    }

    public void setDirector(String director) {
        this.director = director;
    }

}
