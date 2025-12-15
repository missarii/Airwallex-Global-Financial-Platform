package com.airwallex.payment.presentation.rest;

import com.airwallex.payment.application.port.inbound.InitiatePaymentUseCase;
import com.airwallex.payment.application.port.inbound.PaymentQueryUseCase;
import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentParty;
import com.airwallex.payment.domain.model.PaymentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentControllerTest {

    private static final String PAYMENT_BODY =
            "{\"clientReference\":\"REF-1\",\"paymentType\":\"INTERNAL_WALLET\","
                    + "\"sourceWalletId\":\"W-100\",\"destinationWalletId\":\"W-200\","
                    + "\"amount\":100.00,\"currency\":\"AUD\"}";

    private InitiatePaymentUseCase initiatePaymentUseCase;
    private PaymentQueryUseCase paymentQueryUseCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        initiatePaymentUseCase = mock(InitiatePaymentUseCase.class);
        paymentQueryUseCase = mock(PaymentQueryUseCase.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PaymentController(initiatePaymentUseCase, paymentQueryUseCase))
                .setValidator(validator)
                .build();
    }

    private static PaymentOrder initiatedOrder() {
        PaymentParty source = new PaymentParty("CUST-1", "Sender", "W-100", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        PaymentParty destination = new PaymentParty("CUST-2", "Beneficiary", "W-200", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        return PaymentOrder.initiate("IDEM-1", "REF-1", PaymentType.INTERNAL_WALLET,
                source, destination, Money.of(new BigDecimal("100.00"), "AUD"),
                "10001", "Test payment", "CUST-1");
    }

    @Test
    @DisplayName("POST /api/v2/payments returns 202 with the payment id")
    void initiateReturnsAccepted() throws Exception {
        when(initiatePaymentUseCase.initiate(any())).thenReturn(initiatedOrder());

        mockMvc.perform(post("/api/v2/payments")
                        .header("X-Idempotency-Key", "IDEM-1")
                        .header("X-Customer-Id", "CUST-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYMENT_BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.paymentId").exists())
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.paymentType").value("INTERNAL_WALLET"))
                .andExpect(jsonPath("$.clientReference").value("REF-1"));
    }

    @Test
    @DisplayName("A missing idempotency key is rejected")
    void rejectsMissingIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v2/payments")
                        .header("X-Customer-Id", "CUST-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYMENT_BODY))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A blank client reference is rejected")
    void rejectsInvalidPayload() throws Exception {
        String body = "{\"clientReference\":\"   \",\"paymentType\":\"INTERNAL_WALLET\","
                + "\"sourceWalletId\":\"W-100\",\"amount\":10.00,\"currency\":\"AUD\"}";

        mockMvc.perform(post("/api/v2/payments")
                        .header("X-Idempotency-Key", "IDEM-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/v2/payments/{id} returns the payment")
    void getPaymentByIdReturnsOrder() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentQueryUseCase.getById(eq(paymentId), anyString())).thenReturn(initiatedOrder());

        mockMvc.perform(get("/api/v2/payments/{paymentId}", paymentId)
                        .header("X-Customer-Id", "CUST-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").exists())
                .andExpect(jsonPath("$.status").value("INITIATED"));
    }

    @Test
    @DisplayName("GET by idempotency key returns the payment")
    void getPaymentByIdempotencyKeyReturnsOrder() throws Exception {
        when(paymentQueryUseCase.getByIdempotencyKey(eq("IDEM-1"), anyString()))
                .thenReturn(initiatedOrder());

        mockMvc.perform(get("/api/v2/payments/by-idempotency/{key}", "IDEM-1")
                        .header("X-Customer-Id", "CUST-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idempotencyKey").value("IDEM-1"));
    }


}
