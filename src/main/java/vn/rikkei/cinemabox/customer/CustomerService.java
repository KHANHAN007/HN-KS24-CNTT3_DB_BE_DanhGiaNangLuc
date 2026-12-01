package vn.rikkei.cinemabox.customer;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.BadRequestException;
import vn.rikkei.cinemabox.common.DuplicateException;
import vn.rikkei.cinemabox.common.PageResponse;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;

@Service
public class CustomerService {
    private final CustomerRepository repository;
    public CustomerService(CustomerRepository repository) { this.repository = repository; }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest req) {
        if (repository.existsByEmail(req.email())) {
            throw new DuplicateException("Email đã tồn tại");
        }
        Customer c = new Customer();
        c.setFullName(req.fullName());
        c.setEmail(req.email());
        c.setPhone(req.phone());
        c.setMemberLevel(req.memberLevel() == null ? "STANDARD" : req.memberLevel());
        try {
            return CustomerResponse.from(repository.saveAndFlush(c));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateException("Email đã tồn tại");
        }
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return repository.findById(id).map(CustomerResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + id));
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(int page, int size, String memberLevel) {
        if (page < 0 || size < 1 || size > 25) {
            throw new BadRequestException("page phải >= 0; size phải từ 1 đến 25");
        }
        if (memberLevel != null && !memberLevel.equals("STANDARD") && !memberLevel.equals("GOLD")) {
            throw new BadRequestException("memberLevel chỉ nhận STANDARD hoặc GOLD");
        }
        var pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<Customer> result = memberLevel == null
                ? repository.findAll(pageable)
                : repository.findByMemberLevel(memberLevel, pageable);
        return PageResponse.from(result.map(CustomerResponse::from));
    }
}