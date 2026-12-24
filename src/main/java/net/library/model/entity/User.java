package net.library.model.entity;

import lombok.Data;
import lombok.experimental.Accessors;
import net.library.repository.enums.ModerationState;
import net.library.repository.enums.RoleType;
import net.library.repository.enums.UserState;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Accessors(chain = true)
public class User {

    private UUID id;

    private String username;

    private String name;

    private String surname;

    private String password;

    private String email;

    private String phoneNumber;

    private String address;

    private ModerationState moderationState;

    private UserState userState;

    private RoleType roleType;

    private LocalDateTime updatedAt;

    private LocalDateTime createdAt;

    private LocalDateTime deletedAt;
}
