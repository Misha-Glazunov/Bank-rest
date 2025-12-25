package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardCreateRequest;
import com.example.bankcards.dto.request.CardUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.enums.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.List;

public interface BankCardService {

    /**
     * Создание новой банковской карты
     */
    CardResponse createCard(CardCreateRequest request);

    /**
     * Получение карты по ID
     */
    CardResponse getCardById(Long id);

    /**
     * Получение карт пользователя с фильтрацией по статусу
     */
    Page<CardResponse> getUserCards(Long userId, CardStatus status, Pageable pageable);

    /**
     * Получение всех карт с фильтрами (для администратора)
     */
    Page<CardResponse> getAllCards(Long userId, CardStatus status, String cardHolder, Pageable pageable);

    /**
     * Обновление статуса карты
     */
    CardResponse updateCardStatus(Long id, CardStatus status);

    /**
     * Запрос на блокировку карты пользователем
     */
    CardResponse requestCardBlock(Long cardId, Long userId);

    /**
     * Удаление карты
     */
    void deleteCard(Long id);

    /**
     * Перевод между картами пользователя
     */
    void transferBetweenCards(String fromMaskedCard, String toMaskedCard, BigDecimal amount, Long userId);

    /**
     * Проверка и обновление статуса просроченных карт
     */
    void checkExpiredCards();

    /**
     * Получение баланса карты
     */
    BigDecimal getCardBalance(Long cardId, Long userId);

    /**
     * Обновление информации о карте
     */
    CardResponse updateCard(Long id, CardUpdateRequest request);

    /**
     * Поиск карты по маскированному номеру
     */
    CardResponse findCardByMaskedNumber(String maskedCardNumber, Long userId);

    /**
     * Получение всех карт пользователя (без пагинации)
     */
    List<CardResponse> getAllUserCards(Long userId);
}