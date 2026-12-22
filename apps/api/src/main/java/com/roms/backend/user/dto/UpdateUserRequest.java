package com.roms.backend.user.dto;

import com.roms.backend.user.entity.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** @param password bỏ trống nếu không đổi mật khẩu */
public record UpdateUserRequest(
        @Size(min = 8, max = 72, message = "Mật khẩu từ 8 đến 72 ký tự")
        String password,
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,
        @Email(message = "Email không hợp lệ") @Size(max = 100, message = "Email tối đa 100 ký tự")
        String email,
        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone,
        @NotEmpty(message = "Chọn ít nhất một vai trò")
        Set<@NotNull RoleName> roles
) {
}
