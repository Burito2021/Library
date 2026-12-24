package net.library.service;

import net.library.model.request.MostBorrowedBooksFilter;
import net.library.repository.LibraryAnalyticsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibraryAnalyticsServiceTest {

    @InjectMocks
    private LibraryAnalyticsService analyticsService;
    @Mock
    private LibraryAnalyticsRepository analyticsRepository;

    private final UUID bookId = UUID.randomUUID();

    @Test
    void getMostBorrowedBooksReturnsMappedPage() {
        final var pageable = PageRequest.of(0, 10);
        final var projection = new LibraryAnalyticsRepository.MostBorrowedBook(
                bookId, "The Great Gatsby", "F. Scott Fitzgerald", 1925, 5L);

        when(analyticsRepository.findMostBorrowedBooks(
                any(), any(), any(), any(), any(), any(), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(projection), pageable, 1));

        var result = analyticsService.getMostBorrowedBooks(
                new MostBorrowedBooksFilter(
                        LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2024, 12, 31, 0, 0),
                        LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2020, 12, 31, 0, 0),
                        1900, 2000),
                pageable
        );

        assertEquals(1, result.getTotalElements());
        var response = result.getContent().getFirst();
        assertEquals(bookId, response.getBookId());
        assertEquals("The Great Gatsby", response.getTitle());
        assertEquals("F. Scott Fitzgerald", response.getAuthor());
        assertEquals(1925, response.getPublicationYear());
        assertEquals(5L, response.getBorrowCount());
    }

    @Test
    void getMostBorrowedBooksPassesEmptyFilterAsNulls() {
        final var pageable = PageRequest.of(0, 10);
        when(analyticsRepository.findMostBorrowedBooks(
                eq(null), eq(null), eq(null), eq(null), eq(null), eq(null), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var result = analyticsService.getMostBorrowedBooks(
                new MostBorrowedBooksFilter(null, null, null, null, null, null), pageable
        );

        assertEquals(0, result.getTotalElements());
        verify(analyticsRepository).findMostBorrowedBooks(
                null, null, null, null, null, null, pageable
        );
    }

    @Test
    void getMostBorrowedBooksReturnsEmptyPageWhenNoResults() {
        final var pageable = PageRequest.of(0, 10);
        when(analyticsRepository.findMostBorrowedBooks(
                any(), any(), any(), any(), any(), any(), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var result = analyticsService.getMostBorrowedBooks(
                new MostBorrowedBooksFilter(null, null, null, null, null, null), pageable
        );

        assertEquals(0, result.getTotalElements());
        assertEquals(List.of(), result.getContent());
    }

    @Test
    void getCountersReturnsAggregatedCounters() {
        when(analyticsRepository.getCounters()).thenReturn(new LibraryAnalyticsRepository.Counters(42L, 7L, 123L));

        var result = analyticsService.getCounters();

        assertEquals(42L, result.getTotalBooks());
        assertEquals(7L, result.getTotalAuthors());
        assertEquals(123L, result.getTotalBorrows());
    }

    @Test
    void getCountersReturnsZerosWhenNoData() {
        when(analyticsRepository.getCounters()).thenReturn(new LibraryAnalyticsRepository.Counters(0L, 0L, 0L));

        var result = analyticsService.getCounters();

        assertEquals(0L, result.getTotalBooks());
        assertEquals(0L, result.getTotalAuthors());
        assertEquals(0L, result.getTotalBorrows());
    }
}
