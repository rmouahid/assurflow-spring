package com.assurflow.repository;

import com.assurflow.model.MessageIA;
import com.assurflow.model.RoleMessage;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageIARepository extends JpaRepository<MessageIA, Long> {

    List<MessageIA> findTop10ByClientIdOrderByDateCreationDesc(Long clientId);

    long countByClientIdAndRoleAndDateCreationAfter(Long clientId, RoleMessage role, LocalDateTime depuis);
}
