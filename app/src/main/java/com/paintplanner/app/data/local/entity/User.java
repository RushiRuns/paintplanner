package com.paintplanner.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey
    @NonNull
    private String id;
    private String name;
    private String email;

    public User(@NonNull String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    @NonNull
    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }

    public void setId(@NonNull String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
}
