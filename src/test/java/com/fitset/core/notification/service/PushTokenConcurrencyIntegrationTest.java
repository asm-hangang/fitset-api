package com.fitset.core.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockingDetails;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fitset.core.notification.repository.PushTokenRepository;
import com.fitset.core.support.AcceptanceTestSupport;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("푸시 토큰 동시 등록")
@Tag("integration")
class PushTokenConcurrencyIntegrationTest extends AcceptanceTestSupport {

    @MockitoSpyBean
    PushTokenRepository pushTokenRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    private final UUID me = UUID.randomUUID();

    @AfterEach
    void deletePushTokens() {
        transactionTemplate.executeWithoutResult(status -> pushTokenRepository.deleteAllByUserId(me));
    }

    @Test
    @DisplayName("같은 토큰을 동시에 등록해도 둘 다 204 이고 한 건만 남는다")
    void registerSameTokenConcurrently() throws Exception {
        // given
        CyclicBarrier bothLookedUp = new CyclicBarrier(2);
        AtomicInteger lookups = new AtomicInteger();
        Answer<?> realMethod =
                mockingDetails(pushTokenRepository).getMockCreationSettings().getDefaultAnswer();
        doAnswer(invocation -> {
                    Object found = realMethod.answer(invocation);
                    if (lookups.incrementAndGet() <= 2) {
                        bothLookedUp.await(5, TimeUnit.SECONDS);
                    }
                    return found;
                })
                .when(pushTokenRepository)
                .findByToken("fcm-token-1");

        Callable<Integer> register = () -> mockMvc.perform(put("/api/v1/users/me/push-tokens")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"fcm-token-1\"}"))
                .andReturn()
                .getResponse()
                .getStatus();

        // when
        List<Integer> statuses;
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> futures = executor.invokeAll(List.of(register, register));
            statuses = List.of(futures.get(0).get(), futures.get(1).get());
        }

        // then
        assertThat(statuses).containsExactly(204, 204);
        assertThat(pushTokenRepository.findAllByUserId(me)).hasSize(1);
    }
}
