package com.roms.backend.table.controller;

import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.table.dto.TableRequest;
import com.roms.backend.table.dto.TableResponse;
import com.roms.backend.table.service.TableService;
import com.roms.backend.table.service.TableSessionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Tables")
@RestController
@RequestMapping("/api/tables")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;
    private final TableSessionService sessionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<List<TableResponse>> getAll() {
        return ApiResponse.ok(tableService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<TableResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(tableService.getById(id));
    }

    @PostMapping("/{id}/close-session")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<Void> closeSession(@PathVariable Long id) {
        sessionService.closeWithoutPayment(id);
        return ApiResponse.ok(null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<TableResponse> create(@Valid @RequestBody TableRequest request) {
        return ApiResponse.ok(tableService.create(request));
    }

    @PutMapping("/{id}")
    ApiResponse<TableResponse> update(@PathVariable Long id, @Valid @RequestBody TableRequest request) {
        return ApiResponse.ok(tableService.update(id, request));
    }

    @PostMapping("/{id}/regenerate-qr")
    ApiResponse<TableResponse> regenerateQr(@PathVariable Long id) {
        return ApiResponse.ok(tableService.regenerateQr(id));
    }

    @DeleteMapping("/{id}")
    ApiResponse<Void> delete(@PathVariable Long id) {
        tableService.delete(id);
        return ApiResponse.ok(null);
    }
}
