package com.example.bankcards.service;

import com.example.bankcards.dto.request.UserCreateRequest;
import com.example.bankcards.dto.response.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import java.util.List;

public interface UserService {

    /**
     * Получение пользователя по ID
     */
    User findById(Long id);

    /**
     * Получение пользователя по username
     */
    User findByUsername(String username);

    /**
     * Создание нового пользователя
     */
    User createUser(UserCreateRequest request);

    /**
     * Обновление пользователя
     */
    User updateUser(Long id, UserCreateRequest request);

    /**
     * Удаление пользователя
     */
    void deleteUser(Long id);

    /**
     * Получение всех пользователей с фильтрацией по роли
     */
    List<User> findAllUsers(Role role);

    /**
     * Изменение статуса активности пользователя
     */
    User changeUserStatus(Long id, boolean isActive);

    /**
     * Изменение роли пользователя
     */
    User changeUserRole(Long id, Role role);

    /**
     * Получение пользователя в формате ответа
     */
    UserResponse getUserResponse(Long id);

    /**
     * Получение всех пользователей в формате ответа
     */
    List<UserResponse> getAllUserResponses();

    /**
     * Проверка существования пользователя по email
     */
    boolean existsByEmail(String email);

    /**
     * Проверка существования пользователя по username
     */
    boolean existsByUsername(String username);

    /**
     * Получение текущего аутентифицированного пользователя
     */
    User getCurrentUser();
}