package com.example.bankcards.service.impl;

import com.example.bankcards.dto.request.CardCreateRequest;
import com.example.bankcards.dto.request.CardUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.exception.InvalidCardException;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.service.BankCardService;
import com.example.bankcards.service.UserService;
import com.example.bankcards.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class BankCardServiceImpl implements BankCardService {

    private final BankCardRepository bankCardRepository;
    private final UserService userService;
    private final EncryptionUtil encryptionUtil;

    @Override
    @Transactional
    public CardResponse createCard(CardCreateRequest request) {
        User user = userService.findById(request.getUserId());

        String cardNumber = EncryptionUtil.generateCardNumber();
        String encryptedCardNumber = encryptionUtil.encrypt(cardNumber);
        String cardNumberHash = EncryptionUtil.generateHash(cardNumber);

        // Генерация CVV
        String cvv = generateCVV();
        String encryptedCvv = encryptionUtil.encrypt(cvv);

        BankCard card = new BankCard();
        card.setCardNumber(encryptedCardNumber);
        card.setCardNumberHash(cardNumberHash);
        card.setCardHolder(request.getCardHolder());
        card.setExpiryDate(request.getExpiryDate());
        card.setCvv(encryptedCvv);
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(request.getInitialBalance() != null ?
                request.getInitialBalance() : BigDecimal.ZERO);
        card.setUser(user);

        card = bankCardRepository.save(card);

        log.info("Created new card for user {}: {}", user.getUsername(),
                EncryptionUtil.maskCardNumber(cardNumber));

        return convertToResponse(card);
    }

    @Override
    @Transactional(readOnly = true)
    public CardResponse getCardById(Long id) {
        BankCard card = findCardById(id);
        return convertToResponse(card);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CardResponse> getUserCards(Long userId, CardStatus status, Pageable pageable) {
        Page<BankCard> cards;
        if (status != null) {
            cards = bankCardRepository.findAllByUserIdAndStatus(userId, status, pageable);
        } else {
            cards = bankCardRepository.findAllByUserId(userId, pageable);
        }
        return cards.map(this::convertToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CardResponse> getAllCards(Long userId, CardStatus status, String cardHolder, Pageable pageable) {
        Page<BankCard> cards = bankCardRepository.findAllWithFilters(userId, status, cardHolder, pageable);
        return cards.map(this::convertToResponse);
    }

    @Override
    @Transactional
    public CardResponse updateCardStatus(Long id, CardStatus status) {
        BankCard card = findCardById(id);
        card.setStatus(status);
        card = bankCardRepository.save(card);

        log.info("Card {} status changed to {}",
                EncryptionUtil.maskCardNumber(encryptionUtil.decrypt(card.getCardNumber())),
                status);

        return convertToResponse(card);
    }

    @Override
    @Transactional
    public CardResponse requestCardBlock(Long cardId, Long userId) {
        BankCard card = findCardById(cardId);

        if (!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("User can only block their own cards");
        }

        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new InvalidCardException("Only active cards can be blocked");
        }

        if (card.getExpiryDate().isBefore(LocalDate.now())) {
            throw new InvalidCardException("Cannot block expired card");
        }

        card.setStatus(CardStatus.PENDING_BLOCK_REQUEST);
        card = bankCardRepository.save(card);

        log.info("User {} requested block for card {}",
                userId,
                EncryptionUtil.maskCardNumber(encryptionUtil.decrypt(card.getCardNumber())));

        return convertToResponse(card);
    }

    @Override
    @Transactional
    public void deleteCard(Long id) {
        BankCard card = findCardById(id);

        // Нельзя удалять карты с ненулевым балансом
        if (card.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Cannot delete card with positive balance");
        }

        bankCardRepository.delete(card);

        log.info("Deleted card {} for user {}",
                EncryptionUtil.maskCardNumber(encryptionUtil.decrypt(card.getCardNumber())),
                card.getUser().getUsername());
    }

    @Override
    @Transactional
    public void transferBetweenCards(String fromMaskedCard, String toMaskedCard, BigDecimal amount, Long userId) {
        BankCard fromCard = findCardByMaskedNumber(fromMaskedCard);
        BankCard toCard = findCardByMaskedNumber(toMaskedCard);

        validateTransfer(fromCard, toCard, amount, userId);

        // Выполняем перевод
        fromCard.setBalance(fromCard.getBalance().subtract(amount));
        toCard.setBalance(toCard.getBalance().add(amount));

        bankCardRepository.save(fromCard);
        bankCardRepository.save(toCard);

        log.info("Transfer completed: {} from card {} to card {} by user {}",
                amount, fromMaskedCard, toMaskedCard, userId);
    }

    @Override
    @Scheduled(cron = "0 0 0 * * ?") // Ежедневно в полночь
    @Transactional
    public void checkExpiredCards() {
        LocalDate today = LocalDate.now();
        List<BankCard> expiredCards = bankCardRepository
                .findAllByExpiryDateBeforeAndStatusNot(today, CardStatus.EXPIRED);

        for (BankCard card : expiredCards) {
            card.setStatus(CardStatus.EXPIRED);
            log.info("Card {} marked as expired", EncryptionUtil.maskCardNumber(
                    encryptionUtil.decrypt(card.getCardNumber())));
        }

        if (!expiredCards.isEmpty()) {
            bankCardRepository.saveAll(expiredCards);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getCardBalance(Long cardId, Long userId) {
        BankCard card = findCardById(cardId);

        if (!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("User can only view balance of their own cards");
        }

        return card.getBalance();
    }

    @Override
    @Transactional
    public CardResponse updateCard(Long id, CardUpdateRequest request) {
        BankCard card = findCardById(id);

        // Обновляем только разрешенные поля
        card.setCardHolder(request.getCardHolder());
        card.setExpiryDate(request.getExpiryDate());

        // Если дата истечения в прошлом, меняем статус
        if (request.getExpiryDate().isBefore(LocalDate.now())) {
            card.setStatus(CardStatus.EXPIRED);
        }

        card = bankCardRepository.save(card);

        log.info("Updated card {}: holder={}, expiry={}",
                EncryptionUtil.maskCardNumber(encryptionUtil.decrypt(card.getCardNumber())),
                request.getCardHolder(),
                request.getExpiryDate());

        return convertToResponse(card);
    }

    @Override
    @Transactional(readOnly = true)
    public CardResponse findCardByMaskedNumber(String maskedCardNumber, Long userId) {
        BankCard card = findCardByMaskedNumber(maskedCardNumber);

        // Проверяем права доступа
        if (!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("User can only access their own cards");
        }

        return convertToResponse(card);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardResponse> getAllUserCards(Long userId) {
        List<BankCard> cards = bankCardRepository.findAllByUserId(userId, Pageable.unpaged()).getContent();
        return cards.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    private void validateTransfer(BankCard fromCard, BankCard toCard, BigDecimal amount, Long userId) {
        // Проверка владельца
        if (!fromCard.getUser().getId().equals(userId) || !toCard.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("User can only transfer between their own cards");
        }

        // Проверка статуса карт
        if (fromCard.getStatus() != CardStatus.ACTIVE) {
            throw new InvalidCardException("Source card is not active");
        }

        if (toCard.getStatus() != CardStatus.ACTIVE) {
            throw new InvalidCardException("Destination card is not active");
        }

        // Проверка баланса
        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds on source card");
        }

        // Проверка срока действия
        if (fromCard.getExpiryDate().isBefore(LocalDate.now())) {
            throw new InvalidCardException("Source card has expired");
        }

        if (toCard.getExpiryDate().isBefore(LocalDate.now())) {
            throw new InvalidCardException("Destination card has expired");
        }

        // Проверка лимита перевода
        BigDecimal maxTransferAmount = new BigDecimal("1000000");
        if (amount.compareTo(maxTransferAmount) > 0) {
            throw new InvalidCardException("Transfer amount exceeds maximum limit");
        }
    }

    private BankCard findCardById(Long id) {
        return bankCardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));
    }

    private BankCard findCardByMaskedNumber(String maskedCardNumber) {
        // Извлекаем последние 4 цифры из маскированного номера
        String lastFour = maskedCardNumber.substring(maskedCardNumber.length() - 4);

        // Ищем все карты и фильтруем по последним 4 цифрам
        List<BankCard> allCards = bankCardRepository.findAll();

        return allCards.stream()
                .filter(card -> {
                    try {
                        String decrypted = encryptionUtil.decrypt(card.getCardNumber());
                        return decrypted.endsWith(lastFour);
                    } catch (Exception e) {
                        log.error("Error decrypting card number", e);
                        return false;
                    }
                })
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Card not found: " + maskedCardNumber));
    }

    private CardResponse convertToResponse(BankCard card) {
        CardResponse response = new CardResponse();
        response.setId(card.getId());
        response.setMaskedCardNumber(EncryptionUtil.maskCardNumber(
                encryptionUtil.decrypt(card.getCardNumber())));
        response.setCardHolder(card.getCardHolder());
        response.setExpiryDate(card.getExpiryDate());
        response.setStatus(card.getStatus());
        response.setBalance(card.getBalance());
        response.setUserId(card.getUser().getId());
        response.setUserFullName(card.getUser().getFirstName() + " " + card.getUser().getLastName());
        return response;
    }

    private String generateCVV() {
        Random random = new Random();
        return String.format("%03d", random.nextInt(1000));
    }
}