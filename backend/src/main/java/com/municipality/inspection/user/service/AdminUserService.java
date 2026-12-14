package com.municipality.inspection.user.service;

import com.municipality.inspection.auth.exception.DuplicateEmailException;
import com.municipality.inspection.auth.service.PasswordService;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.user.dto.CreateUserRequest;
import com.municipality.inspection.user.dto.UpdateUserRequest;
import com.municipality.inspection.user.dto.UserResponse;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.exception.InvalidUserSortException;
import com.municipality.inspection.user.exception.SelfAdminProtectionException;
import com.municipality.inspection.user.exception.UserNotFoundException;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Profile("!test")
public class AdminUserService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "firstName", "firstName",
            "lastName", "lastName",
            "email", "email",
            "role", "role",
            "active", "active",
            "createdAt", "createdAt"
    );

    private final UserRepository userRepository;
    private final PasswordService passwordService;

    public AdminUserService(
            UserRepository userRepository,
            PasswordService passwordService) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException();
        }
        User user = new User(
                request.firstName(),
                request.lastName(),
                request.email(),
                passwordService.hash(request.password()),
                request.role()
        );
        return toResponse(save(user));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(
            String query,
            Role role,
            Boolean active,
            int page,
            int size,
            String sortBy,
            Sort.Direction direction) {
        String entitySortField = SORT_FIELDS.get(sortBy);
        if (entitySortField == null) {
            throw new InvalidUserSortException(sortBy);
        }
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, entitySortField)
        );
        Page<UserResponse> result = userRepository.search(
                normalize(query),
                role,
                active,
                pageable
        ).map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public UserResponse update(
            Long id,
            UpdateUserRequest request,
            String currentAdminEmail) {
        User user = findById(id);
        protectCurrentAdmin(user, request, currentAdminEmail);
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(
                request.email(),
                id
        )) {
            throw new DuplicateEmailException();
        }
        user.update(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.role(),
                request.active()
        );
        return toResponse(save(user));
    }

    private void protectCurrentAdmin(
            User user,
            UpdateUserRequest request,
            String currentAdminEmail) {
        if (user.getEmail().equalsIgnoreCase(currentAdminEmail)
                && (!request.active()
                || request.role() != Role.ADMIN
                || !request.email().trim().equalsIgnoreCase(
                        currentAdminEmail))) {
            throw new SelfAdminProtectionException();
        }
    }

    private User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    private User save(User user) {
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateEmailException();
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}
