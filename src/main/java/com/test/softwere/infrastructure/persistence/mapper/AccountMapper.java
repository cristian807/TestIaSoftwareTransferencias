package com.test.softwere.infrastructure.persistence.mapper;

import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.entity.AccountStatus;
import com.test.softwere.domain.entity.AccountType;
import com.test.softwere.infrastructure.persistence.entity.AccountEntity;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class AccountMapper {

	public Account toDomain(AccountEntity e) {
		return new Account(
                e.getAccountNumber(),
                AccountType.valueOf(e.getType()),
                e.getHolderDocument(),
				AccountStatus.valueOf(e.getStatus()),
                e.getAvailableBalance(),
                e.isGmfExempt(),
				e.getExemptAccumulatedMonth(),
                YearMonth.parse(e.getExemptMonth()),
                e.getDailyAccumulated(),
				e.getDailyDate());
	}

	public AccountEntity toEntity(Account a) {
		return new AccountEntity(
                a.number(),
                a.type().name(),
                a.holderDocument(),
                a.status().name(),
				a.availableBalance(),
                a.gmfExempt(),
                a.exemptAccumulatedMonth(),
                a.exemptMonth().toString(),
				a.dailyAccumulated(),
                a.dailyDate()
        );
	}
}
