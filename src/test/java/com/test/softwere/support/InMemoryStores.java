package com.test.softwere.support;

import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.exception.DuplicateIdempotencyKeyException;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.domain.repository.MovementRepository;
import com.test.softwere.domain.repository.TransactionRunner;
import com.test.softwere.domain.repository.TransferRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Implementaciones en memoria de los puertos, para probar los casos de uso sin base de datos. */
public final class InMemoryStores {

	private InMemoryStores() {
	}

	public static class Accounts implements AccountRepository {
		public final Map<String, Account> data = new ConcurrentHashMap<>();

		@Override
		public Mono<Account> findByNumber(String number) {
			return Mono.justOrEmpty(data.get(number));
		}

		@Override
		public Mono<Account> findByNumberForUpdate(String number) {
			return findByNumber(number);
		}

		@Override
		public Mono<Account> update(Account account) {
			return Mono.fromSupplier(() -> {
				data.put(account.number(), account);
				return account;
			});
		}
	}

	public static class Transfers implements TransferRepository {
		public final Map<UUID, Transfer> data = new ConcurrentHashMap<>();

		@Override
		public Mono<Transfer> findById(UUID id) {
			return Mono.justOrEmpty(data.get(id));
		}

		@Override
		public Mono<Transfer> findByIdForUpdate(UUID id) {
			return findById(id);
		}

		@Override
		public Mono<Transfer> findByIdempotencyKey(String key) {
			return Mono.justOrEmpty(data.values().stream().filter(t -> t.idempotencyKey().equals(key)).findFirst());
		}

		@Override
		public Mono<Transfer> insert(Transfer transfer) {
			return Mono.defer(() -> {
				boolean duplicated = data.values().stream()
						.anyMatch(t -> t.idempotencyKey().equals(transfer.idempotencyKey()));
				if (duplicated) {
					return Mono.error(new DuplicateIdempotencyKeyException());
				}
				data.put(transfer.id(), transfer);
				return Mono.just(transfer);
			});
		}

		@Override
		public Mono<Transfer> update(Transfer transfer) {
			return Mono.fromSupplier(() -> {
				data.put(transfer.id(), transfer);
				return transfer;
			});
		}

		@Override
		public Flux<Transfer> findInProcessUpdatedBefore(Instant threshold, int limit) {
			return Flux.fromStream(data.values().stream()
					.filter(t -> t.isInProcess() && t.updatedAt().isBefore(threshold))
					.sorted(Comparator.comparing(Transfer::updatedAt))
					.limit(limit));
		}
	}

	public static class Movements implements MovementRepository {
		public final List<Movement> data = new ArrayList<>();

		@Override
		public Mono<Movement> save(Movement movement) {
			return Mono.fromSupplier(() -> {
				data.add(movement);
				return movement;
			});
		}

		@Override
		public Flux<Movement> findByAccount(String accountNumber, Instant from, Instant to, int offset, int limit) {
			return Flux.fromStream(inRange(accountNumber, from, to)
					.sorted(Comparator.comparing(Movement::createdAt).reversed())
					.skip(offset).limit(limit));
		}

		@Override
		public Mono<Long> countByAccount(String accountNumber, Instant from, Instant to) {
			return Mono.just(inRange(accountNumber, from, to).count());
		}

		private java.util.stream.Stream<Movement> inRange(String account, Instant from, Instant to) {
			return data.stream().filter(m -> m.accountNumber().equals(account)
					&& !m.createdAt().isBefore(from) && m.createdAt().isBefore(to));
		}
	}

	public static class PassThroughTransactions implements TransactionRunner {
		@Override
		public <T> Mono<T> inTransaction(Mono<T> work) {
			return work;
		}
	}
}
