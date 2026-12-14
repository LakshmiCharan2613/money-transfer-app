package com.moneytransfer;

import com.moneytransfer.account.AccountApi;
import com.moneytransfer.support.IntegrationTest;
import com.moneytransfer.transfer.TransferApi;
import com.moneytransfer.transfer.TransferApi.TransferCommand;
import com.moneytransfer.transfer.domain.TransferRejectedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ten transfers of 50 from an account holding 300, all at once. Exactly six may succeed.
 * Without the row lock several threads would read balance=300 and the account would be overspent.
 */
class ConcurrentTransferIntegrationTest extends IntegrationTest {

    @Autowired
    private TransferApi transfers;

    @Autowired
    private AccountApi accounts;

    @Test
    void parallelTransfersNeverOverspend() throws Exception {
        long source = openAccount(createUser("Anna"), "EUR", "300");
        long target = openAccount(createUser("Ben"), "EUR", "0");
        int threads = 10;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> oneTransfer = () -> {
            start.await();
            try {
                transfers.transfer(new TransferCommand(source, target, new BigDecimal("50")));
                return true;
            } catch (TransferRejectedException e) {
                return false;
            }
        };
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(oneTransfer));
        }
        start.countDown();

        int succeeded = 0;
        for (Future<Boolean> result : results) {
            succeeded += result.get() ? 1 : 0;
        }
        pool.shutdown();

        assertThat(succeeded).isEqualTo(6);
        assertThat(accounts.get(source).balance()).isEqualByComparingTo("0");
        assertThat(accounts.get(target).balance()).isEqualByComparingTo("300");
    }
}
