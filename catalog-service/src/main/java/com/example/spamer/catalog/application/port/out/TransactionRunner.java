package com.example.spamer.catalog.application.port.out;

import java.util.function.Supplier;

/** Граница транзакции. Application-слой задаёт её, не зная, как она устроена. */
public interface TransactionRunner {

    <T> T inTransaction(Supplier<T> work);

    <T> T readOnly(Supplier<T> work);
}
