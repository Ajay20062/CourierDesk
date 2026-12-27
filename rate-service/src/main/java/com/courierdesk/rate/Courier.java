package com.courierdesk.rate;

import jakarta.persistence.*;

@Entity
@Table(name = "couriers")
public class Courier {
    @Id private String code;
    private String name;
    private boolean enabled;

    protected Courier() {}

    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
