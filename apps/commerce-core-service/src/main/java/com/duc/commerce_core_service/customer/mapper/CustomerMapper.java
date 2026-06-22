package com.duc.commerce_core_service.customer.mapper;

import com.duc.commerce_core_service.customer.dto.request.CreateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerResponse;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public Customer toEntity(CreateCustomerRequest request) {
        Customer customer = new Customer();
        customer.setPhone(request.phone());
        customer.setEmail(request.email());
        customer.setFullName(request.fullName());
        customer.setStatus(CustomerStatus.ACTIVE);
        return customer;
    }

    public void updateEntity(Customer customer, UpdateCustomerRequest request) {
        customer.setPhone(request.phone());
        customer.setEmail(request.email());
        customer.setFullName(request.fullName());
    }

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getFullName(),
                customer.getStatus(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}
