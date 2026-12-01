# Bài làm CinemaBox – Database + Backend

Họ tên: Đặng Khánh An

Mã sinh viên: PTIT070

Lớp: KS24-HN-CNTT3

> Bản ghi này đối chiếu với mã hiện có. Dấu [x] cho biết project đã có mã tương ứng; người nộp cần tự xác nhận phần nào hoàn thành trước từng mốc thời gian và phần nào có sử dụng AI.

## Pha 1 – SQL, API suất chiếu và API khách hàng

### Phần đã có mã trong project

- [x] I1: lọc phim T16/T18, sắp theo age_rating giảm và title tăng.
- [x] I2: suất chiếu phim ACTION từ ngày 04/12 đến hết 06/12/2026, JOIN phim và phòng.
- [x] I3: vé CONFIRMED của các suất ngày 05/12/2026, JOIN booking, khách, suất và phim.
- [x] GET /api/movies/{id}/showtimes: trả DTO suất chiếu theo startTime tăng; phim không tồn tại trả 404.
- [x] F1: tạo bảng refunds với khóa ngoại, UNIQUE, CHECK, NOT NULL và giá trị mặc định.
- [x] F2: thống kê vé CONFIRMED theo ngày chiếu.
- [x] F3: liệt kê phòng có ít nhất 3 suất chiếu bằng HAVING.
- [x] API khách hàng: tạo, xem chi tiết, phân trang, lọc hạng, validate và xử lý email trùng.

Các tệp SQL nằm trong sql/intern và sql/fresher; mã API nằm trong các gói movie, showtime, customer và common. Commit Pha 1 là bd557d0, với thông điệp “Pha 1: CinemaBox”. Tại thời điểm kiểm tra, nhánh main khớp origin/main. **Người nộp cần tự xác nhận commit đã được push trước mốc 90 phút**; lịch sử Git hiện có không xác định được thời điểm bắt đầu bài.

## Pha 2 – đặt vé an toàn

### Cách chống bán vượt số ghế

Trong BookingService.create, lấy suất chiếu bằng ShowtimeRepository.findByIdForUpdate với khóa PESSIMISTIC_WRITE trong giao dịch @Transactional. Các yêu cầu cùng một suất phải chờ nhau; sau khi lấy khóa, service kiểm tra ghế, gọi thanh toán, lưu booking và trừ ghế. schema.sql bổ sung CHECK (available_seats >= 0) để cơ sở dữ liệu từ chối số ghế âm. Test concurrentRequestsNeverOversell cho 5 luồng cùng xin 2 ghế ở suất còn 8 ghế: 4 thành công, 1 bị từ chối; cuối test còn 0 ghế và thêm đúng 4 booking.

### Cách hoàn tác khi thanh toán lỗi

BookingService.create chạy trong @Transactional. PaymentGateway.charge ném PaymentFailedException khi số tiền vượt hạn mức; runtime exception làm giao dịch rollback. Vì vậy lần đặt đó không tạo booking và không trừ ghế. Test paymentFailureRollsBack gọi API, kiểm tra HTTP 402 PAYMENT_FAILED rồi so sánh số ghế và số booking trước/sau.

### Hủy vé

BookingService.cancel khóa suất chiếu rồi khóa booking. Chỉ vé CONFIRMED được chuyển sang CANCELLED và trả lại ghế. Test cancelTwiceDoesNotReturnSeatsTwice kiểm tra hủy lần hai ném InvalidStateException và không trả ghế thêm lần nữa.

### Test đã viết và đã chạy

- TuKiemTraTest.apiMauTraVePhim: API phim mẫu trả đúng dữ liệu.
- TuKiemTraTest.loiKhongTimThayDungDinhDangChung: lỗi không tìm thấy có định dạng chung.
- BookingFlowTest.paymentFailureRollsBack: thanh toán lỗi trả 402 và dữ liệu giữ nguyên.
- BookingFlowTest.concurrentRequestsNeverOversell: đặt đồng thời không bán quá số ghế.
- BookingFlowTest.cancelTwiceDoesNotReturnSeatsTwice: hủy hai lần không hoàn ghế hai lần.

### Nhật ký sử dụng AI

