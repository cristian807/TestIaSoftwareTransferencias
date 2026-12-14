package com.test.softwere.infrastructure.persistence.mapper;

import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.entity.MovementType;
import com.test.softwere.infrastructure.persistence.entity.MovementEntity;
import org.springframework.stereotype.Component;

@Component
public class MovementMapper {

	public Movement toDomain(MovementEntity e) {
		return new Movement(
                e.getId(),
                e.getAccountNumber(),
                e.getTransferId(),
                MovementType.valueOf(e.getType()),
				e.getAmount(),
                e.getCreatedAt()
        );
	}

	public MovementEntity toEntity(Movement m) {
		return new MovementEntity(
                m.id(),
                m.accountNumber(),
                m.transferId(),
                m.type().name(),
                m.amount(),
				m.createdAt()
        );
	}
}
