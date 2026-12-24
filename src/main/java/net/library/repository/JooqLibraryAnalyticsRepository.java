package net.library.repository;

import com.example.jooq.generated.enums.BookActionTypes;
import lombok.RequiredArgsConstructor;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

import static com.example.jooq.generated.Tables.BOOKS;
import static com.example.jooq.generated.Tables.BOOK_ITEMS;
import static com.example.jooq.generated.Tables.BOOK_ITEM_HISTORY;
import static org.jooq.Records.mapping;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.countDistinct;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.select;
import static org.jooq.impl.DSL.selectCount;

// Counts are coerced to Long because jOOQ types them as Integer, while the projections take long.
@Repository
@RequiredArgsConstructor
public class JooqLibraryAnalyticsRepository implements LibraryAnalyticsRepository {
    private final DSLContext dsl;

    @Override
    public Page<MostBorrowedBook> findMostBorrowedBooks(LocalDateTime actionFrom, LocalDateTime actionTo,
                                                        LocalDateTime createdFrom, LocalDateTime createdTo,
                                                        Integer publicationYearFrom, Integer publicationYearTo,
                                                        Pageable pageable) {

        Condition condition = BOOK_ITEM_HISTORY.ACTION_TYPE.eq(BookActionTypes.BORROWED);
        if (actionFrom != null) {
            condition = condition.and(BOOK_ITEM_HISTORY.ACTION_AT.ge(actionFrom));
        }
        if (actionTo != null) {
            condition = condition.and(BOOK_ITEM_HISTORY.ACTION_AT.le(actionTo));
        }
        if (createdFrom != null) {
            condition = condition.and(BOOKS.CREATED_AT.ge(createdFrom));
        }
        if (createdTo != null) {
            condition = condition.and(BOOKS.CREATED_AT.le(createdTo));
        }
        if (publicationYearFrom != null) {
            condition = condition.and(BOOKS.PUBLICATION_YEAR.ge(publicationYearFrom));
        }
        if (publicationYearTo != null) {
            condition = condition.and(BOOKS.PUBLICATION_YEAR.le(publicationYearTo));
        }

        var borrowedBooks = BOOK_ITEM_HISTORY
                .join(BOOK_ITEMS).on(BOOK_ITEMS.ID.eq(BOOK_ITEM_HISTORY.ITEM_ID))
                .join(BOOKS).on(BOOKS.ID.eq(BOOK_ITEMS.BOOK_ID));
        var borrowCount = count(BOOK_ITEM_HISTORY.ID).coerce(Long.class);

        var books = dsl.select(BOOKS.ID, BOOKS.TITLE, BOOKS.AUTHOR, BOOKS.PUBLICATION_YEAR, borrowCount)
                .from(borrowedBooks)
                .where(condition)
                .groupBy(BOOKS.ID, BOOKS.TITLE, BOOKS.AUTHOR, BOOKS.PUBLICATION_YEAR)
                .orderBy(borrowCount.desc(), BOOKS.ID.asc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch(mapping(MostBorrowedBook::new));

        var total = dsl.select(countDistinct(BOOKS.ID).coerce(Long.class))
                .from(borrowedBooks)
                .where(condition)
                .fetchSingle()
                .value1();

        return new PageImpl<>(books, pageable, total);
    }

    @Override
    public Counters getCounters() {
        return dsl.select(
                        field(selectCount().from(BOOKS)).coerce(Long.class),
                        field(select(countDistinct(BOOKS.AUTHOR)).from(BOOKS)).coerce(Long.class),
                        field(selectCount().from(BOOK_ITEM_HISTORY)
                                .where(BOOK_ITEM_HISTORY.ACTION_TYPE.eq(BookActionTypes.BORROWED)))
                                .coerce(Long.class))
                .fetchSingle(mapping(Counters::new));
    }
}
