package com.roms.backend.servicerequest.service;

import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.common.util.QueryUtils;
import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.service.NotificationService;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.repository.OrderRepository;
import com.roms.backend.servicerequest.dto.GuestServiceRequest;
import com.roms.backend.servicerequest.dto.ServiceRequestResponse;
import com.roms.backend.servicerequest.entity.RequestStatus;
import com.roms.backend.servicerequest.entity.RequestType;
import com.roms.backend.servicerequest.entity.ServiceRequest;
import com.roms.backend.servicerequest.repository.ServiceRequestRepository;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.service.TableSessionService;
import com.roms.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceRequestService {

    private final ServiceRequestRepository requestRepository;
    private final OrderRepository orderRepository;
    private final TableSessionService sessionService;
    private final UserService userService;
    private final NotificationService notificationService;

    /** Bấm nhiều lần chỉ tạo một yêu cầu, cho đến khi waiter xử lý xong. */
    @Transactional
    public ServiceRequestResponse create(GuestServiceRequest dto) {
        TableSession session = sessionService.lockActiveByGuestToken(dto.sessionToken());
        return requestRepository
                .findBySessionIdAndTypeAndStatus(session.getId(), dto.type(), RequestStatus.PENDING)
                .map(ServiceRequestResponse::from)
                .orElseGet(() -> createNew(session, dto.type()));
    }

    private ServiceRequestResponse createNew(TableSession session, RequestType type) {
        if (type == RequestType.REQUEST_PAYMENT
                && !orderRepository.existsBySessionIdAndStatusNot(session.getId(), OrderStatus.CANCELLED)) {
            throw BusinessException.conflict("Bàn chưa có order nào để thanh toán");
        }
        ServiceRequest request = requestRepository.save(ServiceRequest.builder().session(session).type(type).build());
        sessionService.refreshTableStatus(session);
        String table = "Bàn " + session.getTable().getTableNumber();
        switch (type) {
            case CALL_WAITER -> notificationService.publish(EventType.CALL_WAITER,
                    table + " gọi nhân viên", session, null);
            case REQUEST_PAYMENT -> notificationService.publish(EventType.PAYMENT_REQUESTED,
                    table + " yêu cầu thanh toán", session, null);
            case REQUEST_SUPPORT -> notificationService.publish(EventType.SUPPORT_REQUESTED,
                    table + " cần hỗ trợ", session, null);
        }
        return ServiceRequestResponse.from(request);
    }

    public PageResponse<ServiceRequestResponse> search(RequestStatus status, int page, int size) {
        // Yêu cầu đang chờ: ai gọi trước xử lý trước. Đã xong: mới nhất lên đầu.
        Sort sort = Sort.by(status == RequestStatus.PENDING ? Sort.Direction.ASC : Sort.Direction.DESC, "id");
        return PageResponse.from(requestRepository.findByStatus(status, QueryUtils.page(page, size, sort))
                .map(ServiceRequestResponse::from));
    }

    public List<RequestType> getPendingTypes(Long sessionId) {
        return requestRepository.findBySessionIdAndStatus(sessionId, RequestStatus.PENDING).stream()
                .map(ServiceRequest::getType).toList();
    }

    @Transactional
    public ServiceRequestResponse complete(Long id, Long staffId) {
        Long tableId = requestRepository.findTableIdByRequestId(id).orElseThrow(ServiceRequestService::notFound);
        sessionService.lockTable(tableId);
        ServiceRequest request = requestRepository.findById(id).orElseThrow(ServiceRequestService::notFound);
        if (request.getStatus() == RequestStatus.COMPLETED) {
            return ServiceRequestResponse.from(request);
        }
        request.setStatus(RequestStatus.COMPLETED);
        request.setHandledBy(userService.getEntity(staffId));
        request.setHandledAt(Instant.now());
        sessionService.refreshTableStatus(request.getSession());
        notificationService.publish(EventType.REQUEST_COMPLETED,
                "Bàn " + request.getSession().getTable().getTableNumber() + ": yêu cầu đã được xử lý",
                request.getSession(), null);
        return ServiceRequestResponse.from(request);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Không tìm thấy yêu cầu");
    }
}
