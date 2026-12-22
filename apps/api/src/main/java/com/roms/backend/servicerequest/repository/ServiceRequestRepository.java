package com.roms.backend.servicerequest.repository;

import com.roms.backend.servicerequest.entity.RequestStatus;
import com.roms.backend.servicerequest.entity.RequestType;
import com.roms.backend.servicerequest.entity.ServiceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    Page<ServiceRequest> findByStatus(RequestStatus status, Pageable pageable);

    List<ServiceRequest> findBySessionIdAndStatus(Long sessionId, RequestStatus status);

    Optional<ServiceRequest> findBySessionIdAndTypeAndStatus(Long sessionId, RequestType type, RequestStatus status);

    boolean existsBySessionIdAndTypeAndStatus(Long sessionId, RequestType type, RequestStatus status);

    @Query("select r.session.table.id from ServiceRequest r where r.id = :id")
    Optional<Long> findTableIdByRequestId(Long id);
}
