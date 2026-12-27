package com.courierdesk.rate;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "pincodes")
public class Pincode {
    @Id private String pin;
    private String city;
    private String state;
    @Column(name = "fetched_at") private Instant fetchedAt;

    protected Pincode() {}

    public Pincode(String pin, String city, String state) {
        this.pin = pin;
        this.city = city;
        this.state = state;
        this.fetchedAt = Instant.now();
    }

    public String getPin() { return pin; }
    public String getCity() { return city; }
    public String getState() { return state; }
}
