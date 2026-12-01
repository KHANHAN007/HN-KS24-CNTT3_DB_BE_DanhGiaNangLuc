package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
public class BookingService {
    private final BookingRepository bookings;
    private final CustomerRepository customers;
    private final ShowtimeRepository showtimes;
    private final PaymentGateway payment;

    public BookingService(BookingRepository bookings, CustomerRepository customers,
                          ShowtimeRepository showtimes, PaymentGateway payment) {
        this.bookings = bookings;
        this.customers = customers;
        this.showtimes = showtimes;
        this.payment = payment;
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        if (req.customerId() == null || req.showtimeId() == null || req.quantity() == null
                || req.quantity() < 1 || req.quantity() > 5) {
            throw new IllegalArgumentException("Dữ liệu đặt vé không hợp lệ");
        }
        Customer customer = customers.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khách hàng id=" + req.customerId()));
        Showtime showtime = showtimes.findByIdForUpdate(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy suất chiếu id=" + req.showtimeId()));
        if (showtime.getAvailableSeats() < req.quantity()) {
            throw new NotEnoughSeatsException("Suất chiếu không đủ ghế trống");
        }

        long base = Math.multiplyExact(showtime.getPrice(), req.quantity().longValue());
        long total = "GOLD".equals(customer.getMemberLevel()) ? base * 95 / 100 : base;
        String paymentRef = payment.charge(customer.getId(), total);
        showtime.setAvailableSeats(showtime.getAvailableSeats() - req.quantity());

        Booking b = new Booking();
        b.setCustomer(customer);
        b.setShowtime(showtime);
        b.setQuantity(req.quantity());
        b.setTotalAmount(total);
        b.setStatus("CONFIRMED");
        b.setPaymentRef(paymentRef);
        return BookingResponse.from(bookings.saveAndFlush(b));
    }

    @Transactional
    public BookingResponse cancel(Long id) {
        Booking existing = bookings.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));
        Long showtimeId = existing.getShowtime().getId();
        Showtime showtime = showtimes.findByIdForUpdate(showtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + showtimeId));
        Booking booking = bookings.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new InvalidStateException("Chỉ có thể hủy vé CONFIRMED");
        }
        booking.setStatus("CANCELLED");
        showtime.setAvailableSeats(showtime.getAvailableSeats() + booking.getQuantity());
        bookings.flush();
        return BookingResponse.from(booking);
    }
}