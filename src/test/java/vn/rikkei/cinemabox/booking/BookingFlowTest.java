package vn.rikkei.cinemabox.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired BookingService service;

    private int seats(long showtimeId) {
        return jdbc.queryForObject("SELECT available_seats FROM showtimes WHERE id = ?",
                Integer.class, showtimeId);
    }

    private int bookingCount(long showtimeId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE showtime_id = ?",
                Integer.class, showtimeId);
    }

    @Test
    void paymentFailureRollsBack() throws Exception {
        int beforeSeats = seats(14);
        int beforeBookings = bookingCount(14);
        mvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content("{\"customerId\":2,\"showtimeId\":14,\"quantity\":5}"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"))
                .andExpect(jsonPath("$.status").value(402));
        assertEquals(beforeSeats, seats(14));
        assertEquals(beforeBookings, bookingCount(14));
    }

    @Test
    void concurrentRequestsNeverOversell() throws Exception {
        int beforeSeats = seats(7);
        int beforeBookings = bookingCount(7);
        assertEquals(8, beforeSeats);
        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        return service.create(new CreateBookingRequest(2L, 7L, 2));
                    } catch (NotEnoughSeatsException ex) {
                        return ex;
                    }
                }));
            }
            start.countDown();
            int success = 0;
            int rejected = 0;
            for (Future<Object> f : futures) {
                Object result = f.get();
                if (result instanceof BookingResponse b) {
                    success++;
                    assertNotNull(b.paymentRef());
                    assertEquals("CONFIRMED", b.status());
                } else {
                    assertInstanceOf(NotEnoughSeatsException.class, result);
                    rejected++;
                }
            }
            assertEquals(4, success);
            assertEquals(1, rejected);
            assertEquals(beforeSeats - success * 2, seats(7));
            assertEquals(beforeBookings + success, bookingCount(7));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void cancelTwiceDoesNotReturnSeatsTwice() {
        BookingResponse made = service.create(new CreateBookingRequest(2L, 6L, 1));
        int afterCreate = seats(6);
        BookingResponse cancelled = service.cancel(made.id());
        assertEquals("CANCELLED", cancelled.status());
        assertEquals(afterCreate + 1, seats(6));
        assertThrows(InvalidStateException.class, () -> service.cancel(made.id()));
        assertEquals(afterCreate + 1, seats(6));
    }
}