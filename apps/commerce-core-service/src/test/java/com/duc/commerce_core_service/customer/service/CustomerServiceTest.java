package com.duc.commerce_core_service.customer.service;

import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerRequest;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.mapper.CustomerMapper;
import com.duc.commerce_core_service.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock private CustomerRepository repository;
    @Mock private PasswordEncoder passwordEncoder;

    private CustomerService service;

    @BeforeEach
    void setUp() {
        service = new CustomerService(
                repository,
                new CustomerMapper(),
                new PaginationHelper(new PaginationProperties(20, 100)),
                passwordEncoder,
                new ContactNormalizationService()
        );
    }

    @Test
    void createNormalizesPhoneAndEmailBeforeSaving() {
        when(repository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new CreateCustomerRequest(" +84 909-000-111 ", " TEST@Example.com ", "Test User"));

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(repository).save(customerCaptor.capture());
        assertThat(customerCaptor.getValue().getPhone()).isEqualTo("+84909000111");
        assertThat(customerCaptor.getValue().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void createRejectsDuplicateNormalizedPhone() {
        Customer existing = new Customer();
        when(repository.findByPhoneAndDeletedAtIsNull("+84909000111")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.create(new CreateCustomerRequest(" +84 909 000 111 ", null, "Test User")))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CUSTOMER_ALREADY_EXISTS));
    }
}
