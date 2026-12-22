package com.roms.backend.table.service;

import com.roms.backend.common.config.AppProperties;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.table.dto.TableRequest;
import com.roms.backend.table.dto.TableResponse;
import com.roms.backend.table.entity.DiningTable;
import com.roms.backend.table.entity.SessionStatus;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.repository.DiningTableRepository;
import com.roms.backend.table.repository.TableSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TableService {

    private final DiningTableRepository tableRepository;
    private final TableSessionRepository sessionRepository;
    private final AppProperties properties;

    public List<TableResponse> getAll() {
        Map<Long, TableSession> sessions = sessionRepository.findByStatus(SessionStatus.ACTIVE).stream()
                .collect(Collectors.toMap(session -> session.getTable().getId(), Function.identity()));
        return tableRepository.findByDeletedFalseOrderByTableNumber().stream()
                .map(table -> TableResponse.from(table, sessions.get(table.getId()), properties.frontendUrl()))
                .toList();
    }

    public TableResponse getById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public TableResponse create(TableRequest request) {
        DiningTable table = DiningTable.builder().qrToken(UUID.randomUUID().toString()).build();
        return save(table, request);
    }

    @Transactional
    public TableResponse update(Long id, TableRequest request) {
        return save(getEntity(id), request);
    }

    /** Đổi mã QR khi mã cũ bị lộ hoặc cần in lại. Mã cũ mất hiệu lực ngay. */
    @Transactional
    public TableResponse regenerateQr(Long id) {
        DiningTable table = getEntity(id);
        table.setQrToken(UUID.randomUUID().toString());
        return toResponse(table);
    }

    @Transactional
    public void delete(Long id) {
        getEntity(id);
        DiningTable table = tableRepository.findByIdForUpdate(id).orElseThrow();
        if (sessionRepository.findByTableIdAndStatus(id, SessionStatus.ACTIVE).isPresent()) {
            throw BusinessException.conflict("Bàn đang có khách, không thể xóa");
        }
        table.setDeleted(true);
    }

    private DiningTable getEntity(Long id) {
        return tableRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn"));
    }

    private TableResponse save(DiningTable table, TableRequest request) {
        String number = request.tableNumber().trim();
        tableRepository.findByTableNumberAndDeletedFalse(number)
                .filter(existing -> !existing.getId().equals(table.getId()))
                .ifPresent(existing -> {
                    throw BusinessException.conflict("Số bàn đã tồn tại");
                });
        table.setTableNumber(number);
        table.setCapacity(request.capacity());
        return toResponse(tableRepository.save(table));
    }

    private TableResponse toResponse(DiningTable table) {
        TableSession session = sessionRepository.findByTableIdAndStatus(table.getId(), SessionStatus.ACTIVE)
                .orElse(null);
        return TableResponse.from(table, session, properties.frontendUrl());
    }
}
