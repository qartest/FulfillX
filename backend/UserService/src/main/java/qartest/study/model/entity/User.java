package qartest.study.model.entity;


import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(schema = "user_schema", name = "users")
public class User {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "email", nullable = false, length = 255, unique = true)
    private String email;

    @Column(name = "firstName", nullable = false, length = 255)
    private String firstName;

    @Column(name = "secondName", length = 255)
    private String secondName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updateAt;

    @PrePersist
    protected void onCreate(){
        OffsetDateTime data = OffsetDateTime.now();
        createdAt = data;
        updateAt = data;
    }

    @PreUpdate
    protected void onUpdate(){
        updateAt = OffsetDateTime.now();
    }


}
