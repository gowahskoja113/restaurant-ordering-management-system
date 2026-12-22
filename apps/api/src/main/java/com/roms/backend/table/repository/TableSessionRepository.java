package com.roms.backend.table.repository;

import com.roms.backend.table.entity.SessionStatus;
import com.roms.backend.table.entity.TableSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TableSessionRepository extends JpaRepository<TableSession, Long> {

    Optional<TableSession> findByTableIdAndStatus(Long tableId, SessionStatus status);

    List<TableSession> findByStatus(SessionStatus status);

    Optional<TableSession> findByGuestToken(String guestToken);

    @Query("select s.table.id from TableSession s where s.guestToken = :guestToken")
    Optional<Long> findTableIdByGuestToken(String guestToken);
}
