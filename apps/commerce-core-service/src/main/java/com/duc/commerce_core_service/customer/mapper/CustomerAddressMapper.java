package com.duc.commerce_core_service.customer.mapper;

import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerAddressResponse;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import org.springframework.stereotype.Component;

@Component
public class CustomerAddressMapper {

    public CustomerAddress toEntity(CreateCustomerAddressRequest request, Customer customer) {
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setDefaultAddress(Boolean.TRUE.equals(request.defaultAddress()));
        apply(address, request.receiverName(), request.receiverPhone(), request.province(), request.district(),
                request.ward(), request.addressLine());
        return address;
    }

    public void updateEntity(CustomerAddress address, UpdateCustomerAddressRequest request, Customer customer) {
        address.setCustomer(customer);
        address.setDefaultAddress(Boolean.TRUE.equals(request.defaultAddress()));
        apply(address, request.receiverName(), request.receiverPhone(), request.province(), request.district(),
                request.ward(), request.addressLine());
    }

    public CustomerAddressResponse toResponse(CustomerAddress address) {
        return new CustomerAddressResponse(
                address.getId(),
                address.getCustomer().getId(),
                address.getReceiverName(),
                address.getReceiverPhone(),
                address.getProvince(),
                address.getDistrict(),
                address.getWard(),
                address.getAddressLine(),
                address.getDefaultAddress(),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }

    private void apply(CustomerAddress address, String receiverName, String receiverPhone, String province,
                       String district, String ward, String addressLine) {
        address.setReceiverName(receiverName);
        address.setReceiverPhone(receiverPhone);
        address.setProvince(province);
        address.setDistrict(district);
        address.setWard(ward);
        address.setAddressLine(addressLine);
    }
}
