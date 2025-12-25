package com.example.bankcards.controller;

import com.example.bankcards.dto.request.CardCreateRequest;
import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.security.UserDetailsImpl;
import com.example.bankcards.service.BankCardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Bank Cards", description = "Управление банковскими картами")
public class CardController {

    private final BankCardService bankCardService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Создать новую карту (только ADMIN)")
    public ResponseEntity<CardResponse> createCard(@Valid @RequestBody CardCreateRequest request) {
        CardResponse response = bankCardService.createCard(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Получить мои карты")
    public ResponseEntity<Page<CardResponse>> getMyCards(
            @AuthenticationPrincipal UserDetailsImpl userDetails,
            @RequestParam(required = false) CardStatus status,
            @PageableDefault(size = 10) Pageable pageable) {

        Page<CardResponse> cards = bankCardService.getUserCards(
                userDetails.getId(), status, pageable);
        return ResponseEntity.ok(cards);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Получить все карты (только ADMIN)")
    public ResponseEntity<Page<CardResponse>> getAllCards(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) CardStatus status,
            @RequestParam(required = false) String cardHolder,
            @PageableDefault(size = 20) Pageable pageable) {

        Page<CardResponse> cards = bankCardService.getAllCards(
                userId, status, cardHolder, pageable);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Получить карту по ID")
    public ResponseEntity<CardResponse> getCard(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {

        CardResponse card = bankCardService.getCardById(id);

        // USER может видеть только свои карты
        if (userDetails.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) &&
                !card.getUserId().equals(userDetails.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(card);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Изменить статус карты (только ADMIN)")
    public ResponseEntity<CardResponse> updateCardStatus(
            @PathVariable Long id,
            @RequestParam CardStatus status) {

        CardResponse card = bankCardService.updateCardStatus(id, status);
        return ResponseEntity.ok(card);
    }

    @PostMapping("/{id}/request-block")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Запросить блокировку карты")
    public ResponseEntity<CardResponse> requestCardBlock(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {

        CardResponse card = bankCardService.requestCardBlock(id, userDetails.getId());
        return ResponseEntity.ok(card);
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Перевод между картами")
    public ResponseEntity<Void> transfer(
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {

        bankCardService.transferBetweenCards(
                request.getFromCardNumber(),
                request.getToCardNumber(),
                request.getAmount(),
                userDetails.getId()
        );

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Удалить карту (только ADMIN)")
    public ResponseEntity<Void> deleteCard(@PathVariable Long id) {
        bankCardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }
}