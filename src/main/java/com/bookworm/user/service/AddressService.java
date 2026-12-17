package com.bookworm.user.service;

import com.bookworm.common.ApiException;
import com.bookworm.user.dto.AddressDto;
import com.bookworm.user.dto.AddressRequest;
import com.bookworm.user.entity.Address;
import com.bookworm.user.mapper.UserMapper;
import com.bookworm.user.repository.AddressRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addresses;
    private final UserMapper mapper;

    @Transactional(readOnly = true)
    public List<AddressDto> list(Long userId) {
        return addresses.findByUserIdOrderByIdAsc(userId).stream().map(mapper::toDto).toList();
    }

    @Transactional
    public AddressDto create(Long userId, AddressRequest req) {
        Address a = new Address();
        a.setUserId(userId);
        mapper.update(req, a);
        // First address becomes the default automatically.
        boolean first = addresses.findByUserIdOrderByIdAsc(userId).isEmpty();
        if (req.isDefault() || first) {
            addresses.clearDefault(userId);
            a.setDefaultAddress(true);
        }
        return mapper.toDto(addresses.save(a));
    }

    @Transactional
    public AddressDto update(Long userId, Long id, AddressRequest req) {
        Address a = owned(userId, id);
        mapper.update(req, a);
        if (req.isDefault()) {
            addresses.clearDefault(userId);
            a.setDefaultAddress(true);
        }
        return mapper.toDto(addresses.save(a));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Address a = owned(userId, id);
        addresses.delete(a);
    }

    /** Ownership-checked lookup; also used by checkout. Returns 404 for other users' addresses. */
    @Transactional(readOnly = true)
    public Address owned(Long userId, Long id) {
        return addresses.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Address not found"));
    }
}
