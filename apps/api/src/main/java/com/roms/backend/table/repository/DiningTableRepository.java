package com.roms.backend.table.repository;

import com.roms.backend.table.entity.DiningTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

    List<DiningTable> findByDeletedFalseOrderByTableNumber();

    Optional<DiningTable> findByIdAndDeletedFalse(Long id);

    Optional<DiningTable> findByQrTokenAndDeletedFalse(String qrToken);

    Optional<DiningTable> findByTableNumberAndDeletedFalse(String tableNumber);

    @Query("select t.id from DiningTable t where t.qrToken = :qrToken and t.deleted = false")
    Optional<Long> findIdByQrToken(String qrToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from DiningTable t where t.id = :id")
    Optional<DiningTable> findByIdForUpdate(Long id);
}
