package com.fitset.api.notification.push.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockingDetails;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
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
import org.junit.jupiter.api.Nested;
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
class PushTokenConcurrencyIntegrationTest extends ApiIntegrationTestSupport {

    @MockitoSpyBean
    PushTokenRepository pushTokenRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    private final UUID me = UUID.randomUUID();

    @AfterEach
    void deletePushTokens() {
        transactionTemplate.executeWithoutResult(status -> pushTokenRepository.deleteAllByUserId(me));
    }

    @Nested
    class 사용자는_기기의_푸시_토큰을_등록할_수_있다 {

        @Test
        void 같은_토큰을_동시에_등록해도_둘_다_204이고_한_건만_남는다() throws Exception {
            // given
            CyclicBarrier bothLookedUp = new CyclicBarrier(2);
            AtomicInteger lookups = new AtomicInteger();
            Answer<?> realMethod = mockingDetails(pushTokenRepository).getMockCreationSettings().getDefaultAnswer();
            doAnswer(invocation -> {
                Object found = realMethod.answer(invocation);
                if (lookups.incrementAndGet() <= 2) {
                    bothLookedUp.await(5, TimeUnit.SECONDS);
                }
                return found;
            }).when(pushTokenRepository).findByToken("fcm-token-1");

            Callable<Integer> register = () -> mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-1\"}"))
                    .andReturn().getResponse().getStatus();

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
}
