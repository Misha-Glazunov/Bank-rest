package com.example.bankcards.repository;

import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.enums.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BankCardRepository extends JpaRepository<BankCard, Long> {

    Optional<BankCard> findByCardNumberHash(String cardNumberHash);

    @Query("SELECT c FROM BankCard c WHERE c.user.id = :userId")
    Page<BankCard> findAllByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT c FROM BankCard c WHERE c.user.id = :userId AND c.status = :status")
    Page<BankCard> findAllByUserIdAndStatus(@Param("userId") Long userId,
                                            @Param("status") CardStatus status,
                                            Pageable pageable);

    List<BankCard> findAllByExpiryDateBeforeAndStatusNot(LocalDate date, CardStatus status);

    @Query("SELECT c FROM BankCard c WHERE " +
            "(:userId IS NULL OR c.user.id = :userId) AND " +
            "(:status IS NULL OR c.status = :status) AND " +
            "(:cardHolder IS NULL OR LOWER(c.cardHolder) LIKE LOWER(CONCAT('%', :cardHolder, '%')))")
    Page<BankCard> findAllWithFilters(@Param("userId") Long userId,
                                      @Param("status") CardStatus status,
                                      @Param("cardHolder") String cardHolder,
                                      Pageable pageable);
}