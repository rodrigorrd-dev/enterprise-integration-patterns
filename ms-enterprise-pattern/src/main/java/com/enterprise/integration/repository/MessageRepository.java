package com.enterprise.integration.repository;

import com.enterprise.integration.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByProcessedFalse();
    List<Message> findByMessageType(String messageType);
    List<Message> findByPriority(String priority);
    List<Message> findBySourceSystem(String sourceSystem);
}
