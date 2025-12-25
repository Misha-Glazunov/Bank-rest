package com.example.bankcards.controller;

import com.example.bankcards.BankCardsApplication;
import com.example.bankcards.dto.request.CardCreateRequest;
import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.security.UserDetailsImpl;
import com.example.bankcards.service.BankCardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = BankCardsApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:testdb",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BankCardService bankCardService;

    @BeforeEach
    void setup() {
        // Setup authentication for tests
        UserDetailsImpl userDetails = new UserDetailsImpl(
                1L,
                "testuser",
                "test@example.com",
                "password",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")),
                true
        );

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void testGetMyCards() throws Exception {
        // Arrange
        CardResponse cardResponse = createTestCardResponse();
        Page<CardResponse> page = new PageImpl<>(List.of(cardResponse), PageRequest.of(0, 10), 1);

        when(bankCardService.getUserCards(eq(1L), any(), any())).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/cards/my")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].maskedCardNumber").value("**** **** **** 1234"))
                .andExpect(jsonPath("$.content[0].balance").value(1000.0));

        verify(bankCardService, times(1)).getUserCards(eq(1L), any(), any());
    }

    @Test
    void testTransferBetweenCards() throws Exception {
        // Arrange
        TransferRequest request = new TransferRequest();
        request.setFromCardNumber("**** **** **** 1234");
        request.setToCardNumber("**** **** **** 5678");
        request.setAmount(BigDecimal.valueOf(100));
        request.setDescription("Test transfer");

        doNothing().when(bankCardService).transferBetweenCards(
                anyString(), anyString(), any(BigDecimal.class), anyLong());

        // Act & Assert
        mockMvc.perform(post("/api/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(bankCardService, times(1)).transferBetweenCards(
                eq("**** **** **** 1234"),
                eq("**** **** **** 5678"),
                eq(BigDecimal.valueOf(100)),
                eq(1L));
    }

    private CardResponse createTestCardResponse() {
        CardResponse response = new CardResponse();
        response.setId(1L);
        response.setMaskedCardNumber("**** **** **** 1234");
        response.setCardHolder("John Doe");
        response.setExpiryDate(LocalDate.now().plusYears(3));
        response.setStatus(CardStatus.ACTIVE);
        response.setBalance(BigDecimal.valueOf(1000));
        response.setUserId(1L);
        response.setUserFullName("John Doe");
        return response;
    }
}