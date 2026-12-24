package net.library.repository;

import net.library.model.entity.User;
import net.library.repository.enums.ModerationState;
import net.library.repository.enums.RoleType;
import net.library.repository.enums.UserState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByUsername(String username);

    List<User> findAll();

    Page<User> findAll(Pageable pageable);

    Page<User> findAllByFilter(String username, ModerationState moderationState, UserState userState, RoleType roleType,
                               LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);

    int deleteByUserId(UUID userId);

    void deleteAll();

    int updateModerationState(UUID userId, ModerationState moderationState);

    int updateUserState(UUID userId, UserState userState);

    int updateRoleType(UUID userId, RoleType roleType);
}
