package com.duc.commerce_core_service.customer.service;

import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.contact.PhoneValidationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import com.duc.commerce_core_service.customer.mapper.CustomerAddressMapper;
import com.duc.commerce_core_service.customer.repository.CustomerAddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerAddressServiceTest {

    @Mock private CustomerAddressRepository repository;
    @Mock private CustomerService customerService;

    private CustomerAddressService service;

    @BeforeEach
    void setUp() {
        service = new CustomerAddressService(
                repository,
                customerService,
                new CustomerAddressMapper(),
                new PaginationHelper(new PaginationProperties(20, 100)),
                new ContactNormalizationService(),
                new PhoneValidationService()
        );
    }

    @Test
    void createSetsFirstAddressAsDefault() {
        UUID customerId = UUID.randomUUID();
        Customer customer = new Customer();
        customer.setId(customerId);
        when(customerService.findActiveById(customerId)).thenReturn(customer);
        when(repository.findByCustomerIdAndDeletedAtIsNull(customerId)).thenReturn(List.of());
        when(repository.save(any(CustomerAddress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new CreateCustomerAddressRequest(
                customerId,
                "Receiver",
                "0909 000 111",
                "HCM",
                "District 1",
                "Ward 1",
                "1 Test St",
                false
        ));

        ArgumentCaptor<CustomerAddress> captor = ArgumentCaptor.forClass(CustomerAddress.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getDefaultAddress()).isTrue();
        assertThat(captor.getValue().getReceiverPhone()).isEqualTo("0909000111");
    }

    @Test
    void deletePromotesOldestRemainingAddressAsDefault() {
        UUID customerId = UUID.randomUUID();
        Customer customer = new Customer();
        customer.setId(customerId);

        CustomerAddress defaultAddress = new CustomerAddress();
        defaultAddress.setId(UUID.randomUUID());
        defaultAddress.setCustomer(customer);
        defaultAddress.setDefaultAddress(true);

        CustomerAddress fallback = new CustomerAddress();
        fallback.setId(UUID.randomUUID());
        fallback.setCustomer(customer);
        fallback.setDefaultAddress(false);
        fallback.setCreatedAt(OffsetDateTime.now().minusDays(1));

        when(repository.findByIdAndDeletedAtIsNull(defaultAddress.getId())).thenReturn(Optional.of(defaultAddress));
        when(repository.findByCustomerIdAndDeletedAtIsNullOrderByCreatedAtAsc(customerId)).thenReturn(List.of(fallback));
        when(repository.save(any(CustomerAddress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.delete(defaultAddress.getId());

        assertThat(fallback.getDefaultAddress()).isTrue();
        verify(repository, times(2)).save(any(CustomerAddress.class));
    }

    @Test
    void validateForCheckoutRejectsInvalidPhone() {
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        CustomerAddress address = new CustomerAddress();
        address.setId(UUID.randomUUID());
        address.setCustomer(customer);
        address.setReceiverName("Receiver");
        address.setReceiverPhone("123");
        address.setProvince("HCM");
        address.setDistrict("District 1");
        address.setWard("Ward 1");
        address.setAddressLine("1 Test St");

        when(repository.findByIdAndDeletedAtIsNull(address.getId())).thenReturn(Optional.of(address));

        assertThatThrownBy(() -> service.validateForCheckout(address.getId(), customer.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_CONTACT));
    }
}
