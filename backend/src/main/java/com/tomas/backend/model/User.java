package com.tomas.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity                                // 1. Le dice a JPA que esta clase es una tabla
@Table(name = "app_users")          // 2. Nombre exacto en PostgreSQL (en snake_case y plural)
public class User {

    @Id                                // 3. Clave primaria (PK)
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Autoincremental
    private Long id;

    @Column(nullable = false)          // 4. Columna obligatoria (NOT NULL)
    private String user_name;

    @Column(nullable = false, unique = true) // Obligatoria y única (ej. email)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    // 6. Constructor vacío OBLIGATORIO para Hibernate/JPA
    protected User() {}

    // 7. Tu constructor para crear objetos válidos
    public User(String userName, String mail, String passwordHash) {
        this.user_name = userName;
        this.email = mail;
        this.passwordHash = passwordHash;
    }

    // 8. Getters (y setters solo para los campos que quieras permitir editar)
    public Long getId() { return id; }
    public String getNombre() { return user_name; }
    public Instant getFechaCreacion() { return this.createdAt;}
    public String getEmail() { return this.email;}
    public String getPasswordHash() { return this.passwordHash; }

}