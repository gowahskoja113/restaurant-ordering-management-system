package com.roms.backend.user.service;

import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.common.util.QueryUtils;
import com.roms.backend.user.dto.CreateUserRequest;
import com.roms.backend.user.dto.UpdateUserRequest;
import com.roms.backend.user.dto.UserResponse;
import com.roms.backend.user.entity.Role;
import com.roms.backend.user.entity.RoleName;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.entity.UserStatus;
import com.roms.backend.user.repository.RoleRepository;
import com.roms.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public PageResponse<UserResponse> search(String keyword, int page, int size) {
        Specification<User> spec = (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) {
                return cb.conjunction();
            }
            String pattern = QueryUtils.contains(keyword);
            return cb.or(
                    cb.like(cb.lower(root.get("username")), pattern, QueryUtils.LIKE_ESCAPE),
                    cb.like(cb.lower(root.get("fullName")), pattern, QueryUtils.LIKE_ESCAPE));
        };
        return PageResponse.from(userRepository
                .findAll(spec, QueryUtils.page(page, size, Sort.by("username")))
                .map(UserResponse::from));
    }

    public UserResponse getById(Long id) {
        return UserResponse.from(getEntity(id));
    }

    public User getEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByUsername(request.username())) {
            throw BusinessException.conflict("Tên đăng nhập đã tồn tại");
        }
        if (email != null && userRepository.existsByEmail(email)) {
            throw BusinessException.conflict("Email đã được sử dụng");
        }
        return UserResponse.from(userRepository.save(User.builder()
                .username(request.username())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .email(email)
                .phone(request.phone())
                .roles(resolveRoles(request.roles()))
                .build()));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request, Long currentUserId) {
        User user = getEntity(id);
        String email = normalizeEmail(request.email());
        if (email != null && userRepository.existsByEmailAndIdNot(email, id)) {
            throw BusinessException.conflict("Email đã được sử dụng");
        }
        if (id.equals(currentUserId) && !request.roles().contains(RoleName.ADMIN)) {
            throw BusinessException.badRequest("Bạn không thể tự bỏ quyền ADMIN của mình");
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(request.phone());
        user.setRoles(resolveRoles(request.roles()));
        if (StringUtils.hasText(request.password())) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeStatus(Long id, UserStatus status, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw BusinessException.badRequest("Bạn không thể tự khóa tài khoản của mình");
        }
        User user = getEntity(id);
        user.setStatus(status);
        return UserResponse.from(user);
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        return names.stream()
                .map(name -> roleRepository.findByName(name)
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò " + name)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private String normalizeEmail(String email) {
        return StringUtils.hasText(email) ? email.trim().toLowerCase() : null;
    }
}
