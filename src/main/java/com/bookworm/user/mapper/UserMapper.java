package com.bookworm.user.mapper;

import com.bookworm.user.dto.AddressDto;
import com.bookworm.user.dto.AddressRequest;
import com.bookworm.user.dto.UserDto;
import com.bookworm.user.entity.Address;
import com.bookworm.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "role", expression = "java(user.getRole().name())")
    UserDto toDto(User user);

    @Mapping(target = "isDefault", source = "defaultAddress")
    AddressDto toDto(Address address);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "defaultAddress", source = "isDefault")
    @Mapping(target = "country", expression = "java(req.country() == null || req.country().isBlank() ? \"India\" : req.country())")
    void update(AddressRequest req, @MappingTarget Address address);
}
