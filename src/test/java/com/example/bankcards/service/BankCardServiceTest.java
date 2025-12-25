package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardCreateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.repository.BankCardRepository;
import com.example.bankcards.service.impl.BankCardServiceImpl;
import com.example.bankcards.util.EncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankCardServiceTest {

    @Mock
    private BankCardRepository bankCardRepository;

    @Mock
    private com.example.bankcards.service.UserService userService;

    @Mock
    private EncryptionUtil encryptionUtil;

    @InjectMocks
    private BankCardServiceImpl bankCardService;

    private User testUser;
    private BankCard testCard;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        testCard = new BankCard();
        testCard.setId(1L);
        testCard.setCardNumber("encrypted_1234567890123456");
        testCard.setCardNumberHash("hash123");
        testCard.setCardHolder("John Doe");
        testCard.setExpiryDate(LocalDate.now().plusYears(3));
        testCard.setStatus(CardStatus.ACTIVE);
        testCard.setBalance(BigDecimal.valueOf(1000));
        testCard.setUser(testUser);
    }

    @Test
    void createCard_ShouldReturnCardResponse() {
        CardCreateRequest request = new CardCreateRequest();
        request.setUserId(1L);
        request.setCardHolder("John Doe");
        request.setExpiryDate(LocalDate.now().plusYears(3));
        request.setInitialBalance(BigDecimal.valueOf(500));

        when(userService.findById(1L)).thenReturn(testUser);

        // Настраиваем шифрование
        when(encryptionUtil.encrypt(anyString())).thenReturn("encrypted_card");
        when(encryptionUtil.decrypt("encrypted_card")).thenReturn("1234567890123456");

        when(bankCardRepository.save(any(BankCard.class))).thenAnswer(invocation -> {
            BankCard savedCard = invocation.getArgument(0);
            savedCard.setId(1L);
            return savedCard;
        });

        CardResponse response = bankCardService.createCard(request);

        assertNotNull(response);
        assertEquals("John Doe", response.getCardHolder());
        verify(bankCardRepository, times(1)).save(any(BankCard.class));
    }

    @Test
    void getUserCards_ShouldReturnPageOfCards() {
        Pageable pageable = Pageable.ofSize(10);
        Page<BankCard> cardPage = new PageImpl<>(List.of(testCard));

        when(bankCardRepository.findAllByUserId(1L, pageable))
                .thenReturn(cardPage);
        when(encryptionUtil.decrypt("encrypted_1234567890123456"))
                .thenReturn("1234567890123456");

        Page<CardResponse> result = bankCardService.getUserCards(1L, null, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("**** **** **** 3456", result.getContent().get(0).getMaskedCardNumber());
    }

    @Test
    void requestCardBlock_WhenUserIsOwner_ShouldChangeStatus() {
        when(bankCardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(encryptionUtil.decrypt("encrypted_1234567890123456"))
                .thenReturn("1234567890123456");
        when(bankCardRepository.save(any(BankCard.class))).thenReturn(testCard);

        CardResponse response = bankCardService.requestCardBlock(1L, 1L);

        assertEquals(CardStatus.PENDING_BLOCK_REQUEST, response.getStatus());
    }

    @Test
    void transferBetweenCards_WhenInsufficientFunds_ShouldThrowException() {
        BankCard fromCard = testCard;
        fromCard.setBalance(BigDecimal.valueOf(100));

        BankCard toCard = new BankCard();
        toCard.setId(2L);
        toCard.setCardNumber("encrypted_9876543210987654");
        toCard.setCardNumberHash("hash456");
        toCard.setBalance(BigDecimal.valueOf(500));
        toCard.setExpiryDate(LocalDate.now().plusYears(2));
        toCard.setStatus(CardStatus.ACTIVE);
        toCard.setUser(testUser);

        // Настраиваем репозиторий
        when(bankCardRepository.findAll()).thenReturn(List.of(fromCard, toCard));

        // Настраиваем расшифровку
        when(encryptionUtil.decrypt("encrypted_1234567890123456"))
                .thenReturn("1234567890123456");
        when(encryptionUtil.decrypt("encrypted_9876543210987654"))
                .thenReturn("9876543210987654");

        assertThrows(InsufficientFundsException.class, () ->
                bankCardService.transferBetweenCards(
                        "**** **** **** 3456",
                        "**** **** **** 7654",
                        BigDecimal.valueOf(200),
                        1L));
    }
}