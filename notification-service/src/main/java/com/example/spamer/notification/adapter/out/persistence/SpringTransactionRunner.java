package com.example.spamer.notification.adapter.out.persistence;

import com.example.spamer.notification.application.port.out.TransactionRunner;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Транзакции через {@link TransactionTemplate}: application-слою не нужен {@code @Transactional}. */
@Component
public class SpringTransactionRunner implements TransactionRunner {

    private final TransactionTemplate write;
    private final TransactionTemplate read;

    public SpringTransactionRunner(PlatformTransactionManager manager) {
        this.write = new TransactionTemplate(manager);
        this.read = new TransactionTemplate(manager);
        this.read.setReadOnly(true);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return write.execute(status -> work.get());
    }

    @Override
    public <T> T readOnly(Supplier<T> work) {
        return read.execute(status -> work.get());
    }
}
