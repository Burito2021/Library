package net.library.repository;

import com.example.jooq.generated.enums.ModerationStateTypes;
import com.example.jooq.generated.enums.RoleTypeTypes;
import com.example.jooq.generated.enums.UserStateTypes;
import lombok.RequiredArgsConstructor;
import net.library.model.entity.User;
import net.library.repository.enums.ModerationState;
import net.library.repository.enums.RoleType;
import net.library.repository.enums.UserState;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.example.jooq.generated.Tables.USERS;
import static org.jooq.impl.DSL.noCondition;

@Repository
@RequiredArgsConstructor
public class JooqUserRepository implements UserRepository {
    private final DSLContext dsl;

    @Override
    public User save(User user) {
        return user.getId() == null ? insert(user) : update(user);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return dsl.selectFrom(USERS)
                .where(USERS.ID.eq(id))
                .fetchOptional(JooqUserRepository::toUser);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(username))
                .fetchOptional(JooqUserRepository::toUser);
    }

    @Override
    public List<User> findAll() {
        return dsl.selectFrom(USERS).fetch(JooqUserRepository::toUser);
    }

    @Override
    public Page<User> findAll(Pageable pageable) {
        return findPage(noCondition(), pageable);
    }

    @Override
    public Page<User> findAllByFilter(String username, ModerationState moderationState, UserState userState,
                                      RoleType roleType, LocalDateTime startDate, LocalDateTime endDate,
                                      Pageable pageable) {
        Condition condition = noCondition();
        if (username != null && !username.isEmpty()) {
            // contains() escapes % and _, so they are matched literally.
            condition = condition.and(USERS.USERNAME.contains(username));
        }
        if (moderationState != null) {
            condition = condition.and(USERS.MODERATION_STATE.eq(toDbModerationState(moderationState)));
        }
        if (userState != null) {
            condition = condition.and(USERS.USER_STATE.eq(toDbUserState(userState)));
        }
        if (roleType != null) {
            condition = condition.and(USERS.ROLE_TYPE.eq(toDbRoleType(roleType)));
        }
        if (startDate != null) {
            condition = condition.and(USERS.CREATED_AT.ge(startDate));
        }
        if (endDate != null) {
            condition = condition.and(USERS.CREATED_AT.le(endDate));
        }
        return findPage(condition, pageable);
    }

    @Override
    public int deleteByUserId(UUID userId) {
        return dsl.deleteFrom(USERS)
                .where(USERS.ID.eq(userId))
                .execute();
    }

    @Override
    public void deleteAll() {
        dsl.deleteFrom(USERS).execute();
    }

    @Override
    public int updateModerationState(UUID userId, ModerationState moderationState) {
        return dsl.update(USERS)
                .set(USERS.MODERATION_STATE, toDbModerationState(moderationState))
                .where(USERS.ID.eq(userId))
                .execute();
    }

    @Override
    public int updateUserState(UUID userId, UserState userState) {
        return dsl.update(USERS)
                .set(USERS.USER_STATE, toDbUserState(userState))
                .where(USERS.ID.eq(userId))
                .execute();
    }

    @Override
    public int updateRoleType(UUID userId, RoleType roleType) {
        return dsl.update(USERS)
                .set(USERS.ROLE_TYPE, toDbRoleType(roleType))
                .where(USERS.ID.eq(userId))
                .execute();
    }

    static User toUser(Record r) {
        return new User()
                .setId(r.get(USERS.ID))
                .setUsername(r.get(USERS.USERNAME))
                .setName(r.get(USERS.NAME))
                .setSurname(r.get(USERS.SURNAME))
                .setPassword(r.get(USERS.PASSWORD))
                .setEmail(r.get(USERS.EMAIL))
                .setPhoneNumber(r.get(USERS.PHONE_NUMBER))
                .setAddress(r.get(USERS.ADDRESS))
                .setModerationState(ModerationState.valueOf(r.get(USERS.MODERATION_STATE).getLiteral()))
                .setUserState(UserState.valueOf(r.get(USERS.USER_STATE).getLiteral()))
                .setRoleType(RoleType.valueOf(r.get(USERS.ROLE_TYPE).getLiteral()))
                .setUpdatedAt(r.get(USERS.UPDATED_AT))
                .setCreatedAt(r.get(USERS.CREATED_AT))
                .setDeletedAt(r.get(USERS.DELETED_AT));
    }

    private Page<User> findPage(Condition condition, Pageable pageable) {
        var users = dsl.selectFrom(USERS)
                .where(condition)
                .orderBy(JooqBookRepository.orderBy(USERS, pageable.getSort()))
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch(JooqUserRepository::toUser);

        return new PageImpl<>(users, pageable, dsl.fetchCount(USERS, condition));
    }

    // States, role and created/updated dates are left to the database defaults, as insertable = false did in JPA.
    private User insert(User user) {
        return dsl.insertInto(USERS)
                .set(USERS.ID, UUID.randomUUID())
                .set(USERS.USERNAME, user.getUsername())
                .set(USERS.NAME, user.getName())
                .set(USERS.SURNAME, user.getSurname())
                .set(USERS.PASSWORD, user.getPassword())
                .set(USERS.EMAIL, user.getEmail())
                .set(USERS.PHONE_NUMBER, user.getPhoneNumber())
                .set(USERS.ADDRESS, user.getAddress())
                .set(USERS.DELETED_AT, user.getDeletedAt())
                .returning()
                .fetchSingle(JooqUserRepository::toUser);
    }

    private User update(User user) {
        var updatedAt = LocalDateTime.now();
        var updated = dsl.update(USERS)
                .set(USERS.USERNAME, user.getUsername())
                .set(USERS.NAME, user.getName())
                .set(USERS.SURNAME, user.getSurname())
                .set(USERS.PASSWORD, user.getPassword())
                .set(USERS.EMAIL, user.getEmail())
                .set(USERS.PHONE_NUMBER, user.getPhoneNumber())
                .set(USERS.ADDRESS, user.getAddress())
                .set(USERS.MODERATION_STATE, toDbModerationState(user.getModerationState()))
                .set(USERS.USER_STATE, toDbUserState(user.getUserState()))
                .set(USERS.ROLE_TYPE, toDbRoleType(user.getRoleType()))
                .set(USERS.UPDATED_AT, updatedAt)
                .set(USERS.CREATED_AT, user.getCreatedAt())
                .set(USERS.DELETED_AT, user.getDeletedAt())
                .where(USERS.ID.eq(user.getId()))
                .execute();

        if (updated == 0) {
            throw new OptimisticLockingFailureException("User was deleted: " + user.getId());
        }
        return user.setUpdatedAt(updatedAt);
    }

    private static ModerationStateTypes toDbModerationState(ModerationState state) {
        return ModerationStateTypes.valueOf(state.name());
    }

    private static UserStateTypes toDbUserState(UserState state) {
        return UserStateTypes.valueOf(state.name());
    }

    private static RoleTypeTypes toDbRoleType(RoleType roleType) {
        return RoleTypeTypes.valueOf(roleType.name());
    }
}
