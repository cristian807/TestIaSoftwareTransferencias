package com.test.softwere.infrastructure.persistence.mapper;

import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.entity.TransferStatus;
import com.test.softwere.infrastructure.persistence.entity.TransferEntity;
import org.springframework.stereotype.Component;

@Component
public class TransferMapper {

	public Transfer toDomain(TransferEntity e) {
		return new Transfer(
                e.getId(),
                e.getIdempotencyKey(),
                e.getRequestFingerprint(),
                e.getOriginAccount(),
				e.getDestinationBank(),
                e.getDestinationAccount(),
                e.getBeneficiaryDocument(),
                e.getAmount(),
				e.getGmf(),
                e.getExemptAmount(),
                e.getBusinessDate(),
                TransferStatus.valueOf(e.getStatus()),
				e.getRejectionReason(),
                e.getNetworkReference(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
	}

	public TransferEntity toEntity(Transfer t) {
		return new TransferEntity(t.id(), t.idempotencyKey(), t.requestFingerprint(), t.originAccount(),
				t.destinationBank(), t.destinationAccount(), t.beneficiaryDocument(), t.amount(), t.gmf(),
				t.exemptAmount(), t.businessDate(), t.status().name(), t.rejectionReason(), t.networkReference(),
				t.createdAt(), t.updatedAt());
	}
}
