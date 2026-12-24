package net.library.repository;

import com.example.jooq.generated.enums.BookItemStatusTypes;
import lombok.RequiredArgsConstructor;
import net.library.model.entity.BookItem;
import net.library.repository.enums.BookItemStatus;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.SelectOnConditionStep;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.example.jooq.generated.Tables.BOOK_ITEMS;
import static com.example.jooq.generated.Tables.USERS;
import static org.jooq.impl.DSL.currentLocalDateTime;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.noCondition;
import static org.jooq.impl.DSL.select;

@Repository
@RequiredArgsConstructor
public class JooqBookItemRepository implements BookItemRepository {
    private final DSLContext dsl;

    @Override
    public BookItem save(BookItem bookItem) {
        return bookItem.getId() == null ? insert(bookItem) : update(bookItem);
    }

    @Override
    public Optional<BookItem> findById(UUID id) {
        return selectWithUser()
                .where(BOOK_ITEMS.ID.eq(id))
                .fetchOptional(JooqBookRepository::toBookItem);
    }

    @Override
    public Optional<BookItem> findByIdAndUserId_Id(UUID bookItemId, UUID userId) {
        return selectWithUser()
                .where(BOOK_ITEMS.ID.eq(bookItemId))
                .and(BOOK_ITEMS.USER_ID.eq(userId))
                .fetchOptional(JooqBookRepository::toBookItem);
    }

    @Override
    public List<BookItem> findAll() {
        return selectWithUser().fetch(JooqBookRepository::toBookItem);
    }

    @Override
    public Page<BookItem> findAllByFilter(UUID bookItemId, UUID bookId, BookItemStatus status, LocalDateTime startDate,
                                          LocalDateTime endDate, Pageable pageable) {
        Condition condition = noCondition();
        if (status != null) {
            condition = condition.and(BOOK_ITEMS.STATUS.eq(toDbStatus(status)));
        }
        if (bookId != null) {
            condition = condition.and(BOOK_ITEMS.BOOK_ID.eq(bookId));
        }
        if (bookItemId != null) {
            condition = condition.and(BOOK_ITEMS.ID.eq(bookItemId));
        }
        if (startDate != null) {
            condition = condition.and(BOOK_ITEMS.CREATED_AT.ge(startDate));
        }
        if (endDate != null) {
            condition = condition.and(BOOK_ITEMS.CREATED_AT.le(endDate));
        }

        var items = selectWithUser()
                .where(condition)
                .orderBy(JooqBookRepository.orderBy(BOOK_ITEMS, pageable.getSort()))
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch(JooqBookRepository::toBookItem);

        return new PageImpl<>(items, pageable, dsl.fetchCount(BOOK_ITEMS, condition));
    }

    @Override
    public List<BookItem> findAvailableBooksByBookId(UUID bookId) {
        return selectWithUser()
                .where(BOOK_ITEMS.STATUS.eq(BookItemStatusTypes.AVAILABLE))
                .and(BOOK_ITEMS.BOOK_ID.eq(bookId))
                .fetch(JooqBookRepository::toBookItem);
    }

    @Override
    public int borrowAction(UUID bookItemId, UUID userId, BookItemStatus status, LocalDateTime currentTime,
                            LocalDate dueDate, BookItemStatus currentStatus) {
        return dsl.update(BOOK_ITEMS)
                .set(BOOK_ITEMS.USER_ID, userId)
                .set(BOOK_ITEMS.STATUS, toDbStatus(status))
                .set(BOOK_ITEMS.BORROWED_AT, currentTime)
                .setNull(BOOK_ITEMS.RETURNED_AT)
                .set(BOOK_ITEMS.UPDATED_AT, currentLocalDateTime())
                .set(BOOK_ITEMS.DUE_DATE, dueDate)
                .where(BOOK_ITEMS.ID.eq(bookItemId))
                .and(BOOK_ITEMS.STATUS.eq(toDbStatus(currentStatus)))
                .execute();
    }

    @Override
    public int returnAction(UUID bookItemId, UUID userId, LocalDateTime currentTime) {
        return dsl.update(BOOK_ITEMS)
                .set(BOOK_ITEMS.STATUS, BookItemStatusTypes.AVAILABLE)
                .set(BOOK_ITEMS.RETURNED_AT, currentTime)
                .set(BOOK_ITEMS.UPDATED_AT, currentLocalDateTime())
                .setNull(BOOK_ITEMS.DUE_DATE)
                .where(BOOK_ITEMS.USER_ID.eq(userId))
                .and(BOOK_ITEMS.ID.eq(bookItemId))
                .execute();
    }

    @Override
    public List<UUID> selectAvailableBookItemIdAndUpdate(UUID bookId, UUID userId, LocalDateTime currentTime,
                                                         LocalDate dueDate) {
        // Lock the chosen copy and skip copies locked by others, so two borrowers never get the same one.
        var available = name("available").as(
                select(BOOK_ITEMS.ID)
                        .from(BOOK_ITEMS)
                        .where(BOOK_ITEMS.STATUS.eq(BookItemStatusTypes.AVAILABLE))
                        .and(BOOK_ITEMS.BOOK_ID.eq(bookId))
                        .limit(1)
                        .forUpdate()
                        .skipLocked());

        return dsl.with(available)
                .update(BOOK_ITEMS)
                .set(BOOK_ITEMS.USER_ID, userId)
                .set(BOOK_ITEMS.STATUS, BookItemStatusTypes.IN_PROGRESS)
                .set(BOOK_ITEMS.BORROWED_AT, currentTime)
                .setNull(BOOK_ITEMS.RETURNED_AT)
                .set(BOOK_ITEMS.UPDATED_AT, currentLocalDateTime())
                .set(BOOK_ITEMS.DUE_DATE, dueDate)
                .where(BOOK_ITEMS.ID.in(select(available.field(BOOK_ITEMS.ID)).from(available)))
                .returning(BOOK_ITEMS.ID)
                .fetch(BOOK_ITEMS.ID);
    }

    @Override
    public void deleteById(UUID id) {
        dsl.deleteFrom(BOOK_ITEMS)
                .where(BOOK_ITEMS.ID.eq(id))
                .execute();
    }

    @Override
    public void deleteAll() {
        dsl.deleteFrom(BOOK_ITEMS).execute();
    }

    // Many to one: each item has at most one user, so a left join returns one row per item.
    private SelectOnConditionStep<Record> selectWithUser() {
        return dsl.select()
                .from(BOOK_ITEMS)
                .leftJoin(USERS).on(USERS.ID.eq(BOOK_ITEMS.USER_ID));
    }

    // Status and the borrow/return dates are left to the database defaults, as insertable = false did in JPA.
    private BookItem insert(BookItem bookItem) {
        var saved = dsl.insertInto(BOOK_ITEMS)
                .set(BOOK_ITEMS.ID, UUID.randomUUID())
                .set(BOOK_ITEMS.BOOK_ID, bookItem.getBookId())
                .set(BOOK_ITEMS.USER_ID, userId(bookItem))
                .set(BOOK_ITEMS.DUE_DATE, bookItem.getDueDate())
                .returning(BOOK_ITEMS.ID, BOOK_ITEMS.CREATED_AT, BOOK_ITEMS.UPDATED_AT, BOOK_ITEMS.VERSION)
                .fetchOne();

        return bookItem.setId(saved.getId())
                .setCreatedAt(saved.getCreatedAt())
                .setUpdatedAt(saved.getUpdatedAt())
                .setVersion(saved.getVersion());
    }

    // The version check replaces JPA's @Version: no row matches if someone else has updated the item meanwhile.
    private BookItem update(BookItem bookItem) {
        var updatedAt = LocalDateTime.now();
        var updated = dsl.update(BOOK_ITEMS)
                .set(BOOK_ITEMS.BOOK_ID, bookItem.getBookId())
                .set(BOOK_ITEMS.STATUS, toDbStatus(bookItem.getStatus()))
                .set(BOOK_ITEMS.USER_ID, userId(bookItem))
                .set(BOOK_ITEMS.BORROWED_AT, bookItem.getBorrowedAt())
                .set(BOOK_ITEMS.RETURNED_AT, bookItem.getReturnedAt())
                .set(BOOK_ITEMS.UPDATED_AT, updatedAt)
                .set(BOOK_ITEMS.CREATED_AT, bookItem.getCreatedAt())
                .set(BOOK_ITEMS.DELETED_AT, bookItem.getDeletedAt())
                .set(BOOK_ITEMS.DUE_DATE, bookItem.getDueDate())
                .set(BOOK_ITEMS.VERSION, bookItem.getVersion() + 1)
                .where(BOOK_ITEMS.ID.eq(bookItem.getId()))
                .and(BOOK_ITEMS.VERSION.eq(bookItem.getVersion()))
                .execute();

        if (updated == 0) {
            throw new OptimisticLockingFailureException("Book item was changed or deleted: " + bookItem.getId());
        }
        return bookItem.setUpdatedAt(updatedAt).setVersion(bookItem.getVersion() + 1);
    }

    private static UUID userId(BookItem bookItem) {
        return bookItem.getUserId() != null ? bookItem.getUserId().getId() : null;
    }

    private static BookItemStatusTypes toDbStatus(BookItemStatus status) {
        return BookItemStatusTypes.valueOf(status.name());
    }
}
