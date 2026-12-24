package net.library.repository;

import com.example.jooq.generated.enums.BookActionTypes;
import lombok.RequiredArgsConstructor;
import net.library.model.entity.BookItemHistory;
import net.library.repository.enums.BookAction;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

import static com.example.jooq.generated.Tables.BOOK_ITEM_HISTORY;

@Repository
@RequiredArgsConstructor
public class JooqBookItemHistoryRepository implements BookItemHistoryRepository {
    private final DSLContext dsl;

    // History rows are only ever added, so there is no update branch.
    @Override
    public BookItemHistory save(BookItemHistory history) {
        history.setId(UUID.randomUUID());

        dsl.insertInto(BOOK_ITEM_HISTORY)
                .set(BOOK_ITEM_HISTORY.ID, history.getId())
                .set(BOOK_ITEM_HISTORY.ITEM_ID, history.getItemId())
                .set(BOOK_ITEM_HISTORY.USER_ID, history.getUserId())
                .set(BOOK_ITEM_HISTORY.ACTION_AT, history.getActionAt())
                .set(BOOK_ITEM_HISTORY.ACTION_TYPE, BookActionTypes.valueOf(history.getActionType().name()))
                .execute();

        return history;
    }

    @Override
    public List<BookItemHistory> findAll() {
        return dsl.selectFrom(BOOK_ITEM_HISTORY)
                .fetch(r -> new BookItemHistory()
                        .setId(r.getId())
                        .setItemId(r.getItemId())
                        .setUserId(r.getUserId())
                        .setActionAt(r.getActionAt())
                        .setActionType(BookAction.valueOf(r.getActionType().getLiteral())));
    }

    @Override
    public void deleteAll() {
        dsl.deleteFrom(BOOK_ITEM_HISTORY).execute();
    }
}
