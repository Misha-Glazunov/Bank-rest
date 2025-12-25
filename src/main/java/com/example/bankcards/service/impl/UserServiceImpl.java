package com.example.bankcards.service.impl;

import com.example.bankcards.dto.request.UserCreateRequest;
import com.example.bankcards.dto.response.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.security.UserDetailsImpl;
import com.example.bankcards.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    @Override
    @Transactional
    public User createUser(UserCreateRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRole(Role.ROLE_USER);
        user.setActive(request.isActive());

        User savedUser = userRepository.save(user);

        log.info("Created new user: {} ({})", savedUser.getUsername(), savedUser.getEmail());

        return savedUser;
    }

    @Override
    @Transactional
    public User updateUser(Long id, UserCreateRequest request) {
        User user = findById(id);

        // Проверяем уникальность email, если он изменился
        if (!user.getEmail().equals(request.getEmail()) &&
                userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());

        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        user = userRepository.save(user);

        log.info("Updated user: {} ({})", user.getUsername(), user.getEmail());

        return user;
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findById(id);

        // Нельзя удалить пользователя, если у него есть активные карты с балансом
        if (user.getCards() != null && !user.getCards().isEmpty()) {
            boolean hasCardsWithBalance = user.getCards().stream()
                    .anyMatch(card -> card.getBalance().compareTo(java.math.BigDecimal.ZERO) > 0);

            if (hasCardsWithBalance) {
                throw new IllegalStateException("Cannot delete user with cards that have positive balance");
            }
        }

        userRepository.delete(user);

        log.info("Deleted user: {} ({})", user.getUsername(), user.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAllUsers(Role role) {
        if (role != null) {
            return userRepository.findAllByRole(role);
        }
        return userRepository.findAll();
    }

    @Override
    @Transactional
    public User changeUserStatus(Long id, boolean isActive) {
        User user = findById(id);
        user.setActive(isActive);

        User updatedUser = userRepository.save(user);

        log.info("Changed user {} status to: {}", user.getUsername(), isActive ? "ACTIVE" : "INACTIVE");

        return updatedUser;
    }

    @Override
    @Transactional
    public User changeUserRole(Long id, Role role) {
        User user = findById(id);
        user.setRole(role);

        User updatedUser = userRepository.save(user);

        log.info("Changed user {} role to: {}", user.getUsername(), role);

        return updatedUser;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserResponse(Long id) {
        User user = findById(id);
        return convertToResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUserResponses() {
        return userRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    @Override
    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof UserDetailsImpl) {
            String username = ((UserDetailsImpl) principal).getUsername();
            return findByUsername(username);
        }

        throw new IllegalStateException("User not authenticated");
    }

    private UserResponse convertToResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setRole(user.getRole());
        response.setActive(user.isActive());
        response.setCreatedAt(user.getCreatedAt());
        response.setUpdatedAt(user.getUpdatedAt());
        response.setCardsCount(user.getCards() != null ? user.getCards().size() : 0);
        return response;
    }
}