package com.roms.backend.notification.repository;

import com.roms.backend.notification.entity.Notification;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
            select n from Notification n
            where (:kitchen = true and n.forKitchen = true) or (:waiter = true and n.forWaiter = true)
            order by n.id desc
            """)
    List<Notification> findRecent(boolean kitchen, boolean waiter, Limit limit);
}
