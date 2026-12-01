package vn.rikkei.cinemabox.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @Pattern(regexp = "^(03|05|07|08|09)[0-9]{8}$",
                message = "Số điện thoại phải có 10 chữ số và đầu số hợp lệ")
        String phone,
        @Pattern(regexp = "STANDARD|GOLD", message = "Chỉ nhận STANDARD hoặc GOLD")
        String memberLevel) {
}